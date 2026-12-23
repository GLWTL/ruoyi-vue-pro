package cn.iocoder.yudao.module.langchain.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 管理后台 - LangChain 聊天请求。
 */
@Schema(description = "管理后台 - LangChain 聊天请求")//Swagger 注解，描述这个 VO 整体含义，次要，文档展示用。
@Data
public class LangChainChatReqVO {

    @Schema(description = "聊天内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "聊天内容不能为空")//校验规则。前端不传 content 或者是空字符串，直接返回提示 “聊天内容不能为空”，不会走到业务代码。
    private String content;//核心字段，保存用户输入的提问内容。

    @Schema(description = "前端会话编号，由 LangChain 按需使用")
    private Long conversationId;//会话 ID，用来区分不同对话、携带历史上下文；非必填，可以不传。

    @Schema(description = "最近三轮已完成的问答，按时间顺序排列")
    @Size(max = 6)
    private List<@NotNull @Valid HistoryMessage> history;//消息列表，里面每一条是 HistoryMessage。

    public record HistoryMessage(
            @NotNull @Pattern(regexp = "user|assistant") String role,
            @NotBlank String content) {
    }//**record 就是 “纯数据盒子”，帮你省去模板代码。**角色+内容

}
