package cn.iocoder.yudao.module.langchain.controller.admin;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.langchain.controller.admin.vo.LangChainChatReqVO;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.ChatAttachment;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.Conversation;
import cn.iocoder.yudao.module.langchain.service.LangChainConversationService.ConversationMessage;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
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
    public CommonResult<List<ConversationMessage>> messages(@RequestParam("id") Long id) {
        return success(conversations.messages(owner(), id));
    }

    @GetMapping("/conversation/attachment")
    @ApiAccessLog(responseEnable = false)
    public ResponseEntity<byte[]> attachment(@RequestParam("turnId") Long turnId,
                                              @RequestParam("position") int position) {
        ChatAttachment image = conversations.attachment(owner(), turnId, position);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(image.contentType()))
                .body(image.data());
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

    @Operation(summary = "发送订单截图和问题（流式）")
    @ApiAccessLog(requestEnable = false)
    @PostMapping(value = "/chat/send-image-stream", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendImageMessage(
            @RequestParam("conversationId") Long conversationId,
            @RequestParam(value = "content", defaultValue = "查询截图里的订单") String content,
            @RequestParam("images") List<MultipartFile> files,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization)
            throws IOException {
        Owner owner = owner();
        if (files.isEmpty() || files.size() > 2) {
            throw new ServiceException(400, "请选择 1 至 2 张订单截图");
        }
        List<ChatAttachment> images = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
                throw new ServiceException(400, "每张截图必须小于等于 2 MB");
            }
            byte[] data = file.getBytes();
            byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
            if (startsWith(data, png)) {
                images.add(new ChatAttachment(MediaType.IMAGE_PNG_VALUE, data));
            } else if (startsWith(data, jpeg)) {
                images.add(new ChatAttachment(MediaType.IMAGE_JPEG_VALUE, data));
            } else {
                throw new ServiceException(400, "订单截图只支持 PNG 和 JPEG");
            }
        }
        LangChainChatReqVO request = new LangChainChatReqVO();
        request.setConversationId(conversationId);
        request.setContent(content);
        return langChainService.streamConversation(request, owner, authorization, images);
    }

    private static boolean startsWith(byte[] data, byte[] signature) {
        return data.length >= signature.length && Arrays.equals(data, 0, signature.length, signature, 0, signature.length);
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
