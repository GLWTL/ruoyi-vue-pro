package cn.iocoder.yudao.module.langchain.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 外部 LangChain 模块配置。
 */
@Configuration//告诉 Spring：这是配置类
@EnableConfigurationProperties(LangChainProperties.class)//告诉 Spring：注册并绑定 LangChainProperties
public class LangChainConfiguration {
}
