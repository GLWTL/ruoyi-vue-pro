package cn.iocoder.yudao.module.langchain.service;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.langchain.client.LangChainClient;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.ChatAttachment;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.Owner;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

/**
 * LangChain 聊天服务。
 */
@Service
@Slf4j
public class LangChainService {

    @Resource
    private LangChainClient langChainClient;

    @Resource
    private LangChainConversationService conversations;

    public Flux<String> streamChat(LangChainChatReqVO reqVO, String authorization, String tenantId) {
        return langChainClient.streamChat(reqVO.getContent(), reqVO.getConversationId(),
                reqVO.getHistory(), authorization, tenantId);
    }

    public Flux<String> streamConversation(LangChainChatReqVO request, Owner owner, String authorization) {
        return streamConversation(request, owner, authorization, List.of());
    }

    public Flux<String> streamConversation(LangChainChatReqVO request, Owner owner, String authorization,
                                           List<ChatAttachment> images) {
        long id = request.getConversationId();
        var history = conversations.recentHistory(owner, id);
        List<byte[]> imageData = images.stream().map(ChatAttachment::data).toList();
        return Flux.defer(() -> {
            StringBuilder answer = new StringBuilder();
            return langChainClient.streamChat(request.getContent(), id, history, authorization,
                            Long.toString(owner.tenantId()), imageData)
                    .concatMap(event -> {
                        JsonNode payload = JsonUtils.parseObject(event, JsonNode.class);
                        String type = payload.path("type").asText();
                        if ("delta".equals(type)) {
                            answer.append(payload.path("content").asText());
                        }
                        if ("done".equals(type)) {
                            if (answer.toString().isBlank()) {
                                return Mono.just("{\"type\":\"error\",\"message\":\"未收到可保存的回答，请重试。\"}");
                            }
                            return Mono.fromCallable(() -> {
                                conversations.saveTurn(owner, id, request.getContent(), answer.toString(), images);
                                return event;
                            }).subscribeOn(Schedulers.boundedElastic());
                        }
                        return Mono.just(event);
                    })
                    .onErrorResume(error -> {
                        log.warn("Failed to stream or save LangChain conversation {}", id, error);
                        return Mono.just("{\"type\":\"error\",\"message\":\"聊天请求失败，或未能保存本轮记录，请重试。\"}");
                    });
        });
    }
}
