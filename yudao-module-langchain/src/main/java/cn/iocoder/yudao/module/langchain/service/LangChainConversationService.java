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

@Service
public class LangChainConversationService {

    public record Owner(long tenantId, long userId) {}
    public record Conversation(String id, String title) {}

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

    public List<HistoryMessage> messages(Owner owner, long id) {
        return readMessages(owner, id, false);
    }

    public List<HistoryMessage> recentHistory(Owner owner, long id) {
        return readMessages(owner, id, true);
    }

    private List<HistoryMessage> readMessages(Owner owner, long id, boolean recent) {
        Integer exists = jdbc.queryForObject("""
                SELECT COUNT(*) FROM langchain_conversation
                WHERE id = ? AND tenant_id = ? AND user_id = ?
                """, Integer.class, id, owner.tenantId(), owner.userId());
        if (exists == null || exists == 0) {
            throw missingConversation();
        }
        String query = """
                SELECT t.question, t.answer FROM langchain_chat_turn t
                JOIN langchain_conversation c ON c.id = t.conversation_id
                WHERE c.id = ? AND c.tenant_id = ? AND c.user_id = ?
                """ + (recent ? " ORDER BY t.id DESC LIMIT 3" : " ORDER BY t.id");
        List<List<HistoryMessage>> turns = jdbc.query(query, (row, index) -> List.of(
                        new HistoryMessage("user", row.getString("question")),
                        new HistoryMessage("assistant", row.getString("answer"))),
                id, owner.tenantId(), owner.userId());
        List<HistoryMessage> messages = new ArrayList<>();
        for (int index = 0; index < turns.size(); index++) {
            messages.addAll(turns.get(recent ? turns.size() - 1 - index : index));
        }
        return messages;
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
    public void saveTurn(Owner owner, long id, String question, String answer) {
        String title = question.strip();
        title = title.substring(0, title.offsetByCodePoints(0, Math.min(24, title.codePointCount(0, title.length()))));
        // Lock the parent before inserting so deletion cannot leave an orphan turn.
        if (jdbc.queryForList("""
                SELECT id FROM langchain_conversation
                WHERE id = ? AND tenant_id = ? AND user_id = ? FOR UPDATE
                """, Long.class, id, owner.tenantId(), owner.userId()).isEmpty()) {
            throw missingConversation();
        }
        jdbc.update("INSERT INTO langchain_chat_turn (conversation_id, question, answer) VALUES (?, ?, ?)",
                id, question, answer);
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
