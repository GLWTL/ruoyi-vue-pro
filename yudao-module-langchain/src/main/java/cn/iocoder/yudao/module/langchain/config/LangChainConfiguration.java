package cn.iocoder.yudao.module.langchain.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 外部 LangChain 模块配置。
 */
@Configuration
@EnableConfigurationProperties(LangChainProperties.class)
public class LangChainConfiguration {
}
