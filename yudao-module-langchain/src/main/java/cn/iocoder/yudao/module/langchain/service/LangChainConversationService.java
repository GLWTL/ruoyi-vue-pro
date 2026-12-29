package cn.iocoder.yudao.module.langchain.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO.HistoryMessage;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Service
public class LangChainConversationService {

    public record Owner(long tenantId, long userId) {}
    public record Conversation(String id, String title) {}
    public record AttachmentRef(String turnId, int position) {}
    public record ChatAttachment(String contentType, byte[] data) {}
    public record ConversationMessage(String role, String content, List<AttachmentRef> attachments) {}
    private record ChatTurn(String id, String question, String answer, int attachmentCount) {}

    @Resource
    private JdbcTemplate jdbc;

    public String create(Owner owner) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                    "INSERT INTO langchain_conversation (tenant_id, user_id) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, owner.tenantId());
            statement.setLong(2, owner.userId());
            return statement;
        }, keys);
        return keys.getKey().toString();
    }

    public List<Conversation> list(Owner owner) {
        return jdbc.query("""
                SELECT id, COALESCE(title, '新对话') AS title
                FROM langchain_conversation WHERE tenant_id = ? AND user_id = ?
                ORDER BY updated_at DESC, id DESC
                """, (row, index) -> new Conversation(row.getString("id"), row.getString("title")),
                owner.tenantId(), owner.userId());
    }

    public List<ConversationMessage> messages(Owner owner, long id) {
        List<ConversationMessage> messages = new ArrayList<>();
        for (ChatTurn turn : readTurns(owner, id, false)) {
            List<AttachmentRef> attachments = IntStream.range(0, turn.attachmentCount())
                    .mapToObj(position -> new AttachmentRef(turn.id(), position)).toList();
            messages.add(new ConversationMessage("user", turn.question(), attachments));
            messages.add(new ConversationMessage("assistant", turn.answer(), List.of()));
        }
        return messages;
    }

    public List<HistoryMessage> recentHistory(Owner owner, long id) {
        List<ChatTurn> turns = readTurns(owner, id, true);
        List<HistoryMessage> messages = new ArrayList<>();
        for (int index = turns.size() - 1; index >= 0; index--) {
            ChatTurn turn = turns.get(index);
            messages.add(new HistoryMessage("user", turn.question()));
            messages.add(new HistoryMessage("assistant", turn.answer()));
        }
        return messages;
    }

    private List<ChatTurn> readTurns(Owner owner, long id, boolean recent) {
        Integer exists = jdbc.queryForObject("""
                SELECT COUNT(*) FROM langchain_conversation
                WHERE id = ? AND tenant_id = ? AND user_id = ?
                """, Integer.class, id, owner.tenantId(), owner.userId());
        if (exists == null || exists == 0) {
            throw missingConversation();
        }
        String count = recent ? "0" : "(SELECT COUNT(*) FROM langchain_chat_attachment a WHERE a.turn_id = t.id)";
        String query = "SELECT t.id, t.question, t.answer, " + count + " AS attachment_count " + """
                FROM langchain_chat_turn t
                JOIN langchain_conversation c ON c.id = t.conversation_id
                WHERE c.id = ? AND c.tenant_id = ? AND c.user_id = ?
                """ + (recent ? " ORDER BY t.id DESC LIMIT 3" : " ORDER BY t.id");
        return jdbc.query(query, (row, index) -> new ChatTurn(row.getString("id"),
                        row.getString("question"), row.getString("answer"), row.getInt("attachment_count")),
                id, owner.tenantId(), owner.userId());
    }

    public ChatAttachment attachment(Owner owner, long turnId, int position) {
        return jdbc.query("""
                SELECT a.content_type, a.content FROM langchain_chat_attachment a
                JOIN langchain_chat_turn t ON t.id = a.turn_id
                JOIN langchain_conversation c ON c.id = t.conversation_id
                WHERE a.turn_id = ? AND a.position = ? AND c.tenant_id = ? AND c.user_id = ?
                """, (row, index) -> new ChatAttachment(row.getString("content_type"), row.getBytes("content")),
                turnId, position, owner.tenantId(), owner.userId()).stream().findFirst()
                .orElseThrow(() -> new ServiceException(404, "截图不存在或已删除"));
    }

    public void delete(Owner owner, long id) {
        if (jdbc.update("DELETE FROM langchain_conversation WHERE id = ? AND tenant_id = ? AND user_id = ?",
                id, owner.tenantId(), owner.userId()) == 0) {
            throw missingConversation();
        }
    }

    public void rename(Owner owner, long id, String title) {
        if (jdbc.update("UPDATE langchain_conversation SET title = ? WHERE id = ? AND tenant_id = ? AND user_id = ?",
                title, id, owner.tenantId(), owner.userId()) == 0) {
            throw missingConversation();
        }
    }

    @Transactional
    public void saveTurn(Owner owner, long id, String question, String answer, List<ChatAttachment> images) {
        String title = question.strip();
        title = title.substring(0, title.offsetByCodePoints(0, Math.min(24, title.codePointCount(0, title.length()))));
        // Lock the parent before inserting so deletion cannot leave an orphan turn.
        if (jdbc.queryForList("""
                SELECT id FROM langchain_conversation
                WHERE id = ? AND tenant_id = ? AND user_id = ? FOR UPDATE
                """, Long.class, id, owner.tenantId(), owner.userId()).isEmpty()) {
            throw missingConversation();
        }
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                    "INSERT INTO langchain_chat_turn (conversation_id, question, answer) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, id);
            statement.setString(2, question);
            statement.setString(3, answer);
            return statement;
        }, keys);
        for (int position = 0; position < images.size(); position++) {
            ChatAttachment image = images.get(position);
            jdbc.update("INSERT INTO langchain_chat_attachment (turn_id, position, content_type, content) VALUES (?, ?, ?, ?)",
                    keys.getKey().longValue(), position, image.contentType(), image.data());
        }
        jdbc.update("""
                UPDATE langchain_conversation
                SET title = COALESCE(title, ?), updated_at = CURRENT_TIMESTAMP(3)
                WHERE id = ? AND tenant_id = ? AND user_id = ?
                """, title, id, owner.tenantId(), owner.userId());
    }

    private ServiceException missingConversation() {
        return new ServiceException(404, "会话不存在或已删除");
    }
}
