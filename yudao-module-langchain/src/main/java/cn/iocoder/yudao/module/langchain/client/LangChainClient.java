package cn.iocoder.yudao.module.langchain.client;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.langchain.config.LangChainProperties;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO.HistoryMessage;
import jakarta.annotation.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 访问外部 FastAPI / LangChain 服务的客户端。
 */
@Component//把这个类交给 Spring 管理，后面可以 @Resource 注入。
public class LangChainClient {

    @Resource
    private LangChainProperties properties;

    public Flux<String> streamChat(String content, Long conversationId, List<HistoryMessage> history,
                                   String authorization, String tenantId) {
        return streamChat(content, conversationId, history, authorization, tenantId, List.of());
    }

    public Flux<String> streamChat(String content, Long conversationId, List<HistoryMessage> history,
                                   String authorization, String tenantId, List<byte[]> images) {
        if (!properties.isEnable()) {
            return Flux.error(new IllegalStateException("LangChain 转发未启用，请设置 yudao.langchain.enable=true"));
        }
        Map<String, Object> body = new HashMap<>();
        body.put("content", content);
        body.put("conversationId", conversationId);
        if (history != null && !history.isEmpty()) {
            body.put("history", history);
        }
        if (!images.isEmpty()) {
            body.put("images", images);
        }
        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .build()
                .post()
                .uri(properties.getChatPath())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .headers(headers -> copySecurityHeaders(headers, authorization, tenantId))
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(String.class);
    }

    private static void copySecurityHeaders(HttpHeaders headers, String authorization, String tenantId) {
        if (StrUtil.isNotBlank(authorization)) {
            headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }
        if (StrUtil.isNotBlank(tenantId)) {
            headers.set(WebFrameworkUtils.HEADER_TENANT_ID, tenantId);
        }
    }

}
