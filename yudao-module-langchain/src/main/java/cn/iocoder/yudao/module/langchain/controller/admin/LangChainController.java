package cn.iocoder.yudao.module.langchain.controller.admin;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO.HistoryMessage;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.Conversation;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.Owner;
import cn.iocoder.yudao.module.langchain.service.LangChainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
/**
 * 管理后台 - 外部 LangChain 聊天接口。
 */
@Tag(name = "管理后台 - LangChain")
@RestController//标识为接口类
@RequestMapping("/ai/langchain")//是后端暴露的接口路由，前端通过这个地址调用流式聊天能力。
public class LangChainController {

    @Resource
    private LangChainService langChainService;

    @Resource
    private LangChainConversationService conversations;

    @PostMapping("/conversation/create")
    public CommonResult<String> createConversation() {
        return success(conversations.create(owner()));
    }

    @GetMapping("/conversation/list")
    public CommonResult<List<Conversation>> listConversations() {
        return success(conversations.list(owner()));
    }

    @GetMapping("/conversation/messages")
    public CommonResult<List<HistoryMessage>> messages(@RequestParam("id") Long id) {
        return success(conversations.messages(owner(), id));
    }

    @DeleteMapping("/conversation/delete")
    public CommonResult<Boolean> deleteConversation(@RequestParam("id") Long id) {
        conversations.delete(owner(), id);
        return success(true);
    }

    @PutMapping("/conversation/rename")
    public CommonResult<Boolean> renameConversation(@Valid @RequestBody RenameConversationRequest request) {
        conversations.rename(owner(), request.id(), request.title().strip());
        return success(true);
    }

    public record RenameConversationRequest(@NotNull Long id, @NotBlank @Size(max = 64) String title) {}

    @Operation(summary = "发送消息到 LangChain（流式）")//纯给接口文档看的备注，不参与请求流转。
    @PostMapping(value = "/chat/send-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)//produces = MediaType.TEXT_EVENT_STREAM_VALUE
    public Flux<String> sendChatMessageStream(@Valid @RequestBody LangChainChatReqVO reqVO,//required = false代表不传也不会直接报错，后续由业务自己判断。
                                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                               @RequestHeader(value = WebFrameworkUtils.HEADER_TENANT_ID, required = false) String tenantId) {
        if (reqVO.getConversationId() == null) {
            return langChainService.streamChat(reqVO, authorization, tenantId);
        }
        return langChainService.streamConversation(reqVO, owner(), authorization);
    }

    private Owner owner() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        Long tenantId = TenantContextHolder.getTenantId();
        if (userId == null || tenantId == null) {
            throw new ServiceException(401, "请登录后使用会话");
        }
        return new Owner(tenantId, userId);
    }
}
//`@RequestBody` 就是：把前端发来的 JSON 请求体，自动转换成 Java 对象。
