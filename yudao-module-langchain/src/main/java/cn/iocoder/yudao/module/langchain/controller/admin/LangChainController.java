package cn.iocoder.yudao.module.langchain.controller.admin;

import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO;
import cn.iocoder.yudao.module.langchain.service.LangChainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * 管理后台 - 外部 LangChain 聊天接口。
 */
@Tag(name = "管理后台 - LangChain")
@RestController//标识为接口类
@RequestMapping("/ai/langchain")//是后端暴露的接口路由，前端通过这个地址调用流式聊天能力。
public class LangChainController {

    @Resource
    private LangChainService langChainService;

    @Operation(summary = "发送消息到 LangChain（流式）")//纯给接口文档看的备注，不参与请求流转。
    @PostMapping(value = "/chat/send-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendChatMessageStream(@Valid @RequestBody LangChainChatReqVO reqVO,//required = false代表不传也不会直接报错，后续由业务自己判断。
                                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                               @RequestHeader(value = WebFrameworkUtils.HEADER_TENANT_ID, required = false) String tenantId) {
        return langChainService.streamChat(reqVO, authorization, tenantId);
    }

}