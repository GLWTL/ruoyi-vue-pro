package cn.iocoder.yudao.module.langchain.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 外部 LangChain 服务配置。
 */
@ConfigurationProperties(prefix = "yudao.langchain")//去 yml 文件里，找以 `yudao.langchain` 开头的配置，自动映射到这个类的字段。
@Data
public class LangChainProperties {

    /** 是否启用 Java 到 FastAPI 的转发 */
    private boolean enable = false;

    /** FastAPI 服务地址 */
    private String baseUrl = "http://127.0.0.1:8000";

    /** FastAPI 流式聊天路径 */
    private String chatPath = "/agent/chat/stream";

}
