package cn.iocoder.yudao.module.langchain.service;

import cn.iocoder.yudao.module.langchain.client.LangChainClient;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * LangChain 聊天服务。
 */
@Service
public class LangChainService {

    @Resource
    private LangChainClient langChainClient;

    public Flux<String> streamChat(LangChainChatReqVO reqVO, String authorization, String tenantId) {
        return langChainClient.streamChat(reqVO.getContent(), reqVO.getConversationId(),
                reqVO.getHistory(), authorization, tenantId);
    }

}
