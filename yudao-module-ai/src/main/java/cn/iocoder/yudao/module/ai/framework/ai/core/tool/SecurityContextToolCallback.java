package cn.iocoder.yudao.module.ai.framework.ai.core.tool;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.function.Supplier;

/**
 * 带调用用户安全上下文的 Tool 回调包装器。
 *
 * <p>Spring AI 的流式 Tool 调用可能在请求线程之外执行。该包装器在真正调用 Tool 前恢复
 * 当前请求的认证信息，使 {@code @PreAuthorize} 按实际登录用户校验权限。</p>
 */
public class SecurityContextToolCallback implements ToolCallback {

    private final ToolCallback delegate;

    private final Authentication authentication;

    /**
     * 发起聊天请求时的租户编号。
     */
    private final Long tenantId;

    public SecurityContextToolCallback(ToolCallback delegate, Authentication authentication, Long tenantId) {
        this.delegate = delegate;
        this.authentication = authentication;
        this.tenantId = tenantId;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return callWithSecurityContext(() -> delegate.call(toolInput));
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        return callWithSecurityContext(() -> delegate.call(toolInput, toolContext));
    }

    private String callWithSecurityContext(Supplier<String> action) {
        SecurityContext previousContext = SecurityContextHolder.getContext();
        SecurityContext toolContext = SecurityContextHolder.createEmptyContext();
        toolContext.setAuthentication(authentication);
        try {
            SecurityContextHolder.setContext(toolContext);
            return tenantId != null ? TenantUtils.execute(tenantId, action::get) : action.get();
        } finally {
            SecurityContextHolder.setContext(previousContext);
        }
    }

}
