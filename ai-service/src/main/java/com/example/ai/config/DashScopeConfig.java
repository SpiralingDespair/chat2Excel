package com.example.ai.config;



import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云通义千问配置
 */
@Configuration
public class DashScopeConfig {
    //dashscope密钥
    @Value("${spring.ai.alibaba.dashscope.api-key}")
    private String apiKey;
    //dashscope的模型
    @Value("${spring.ai.alibaba.dashscope.chat.options.model}")
    private String model;
    //dashscope温度
    @Value("${spring.ai.alibaba.dashscope.chat.options.temperature}")
    private Double temperature;
    //生成最大token数
    @Value("${spring.ai.alibaba.dashscope.chat.options.max-tokens}")
    private Integer maxTokens;
    //最大连接超时时间
    @Value("${spring.ai.alibaba.dashscope.http.connect-timeout}")
    private Integer connectTimeout;
    //最大读入超时时间
    @Value("${spring.ai.alibaba.dashscope.http.read-timeout}")
    private Integer readTimeout;
    //最大写入超时时间
    @Value("${spring.ai.alibaba.dashscope.http.write-timeout}")
    private Integer writeTimeout;

    @Bean("dashScopeLlmConfig")
    public LlmConfig dashScopeLlmConfig() {
        LlmConfig config = new LlmConfig();
        config.setProviderName("dashscope");
        config.setApiKey(apiKey);
        config.setModel(model);
        config.setBaseUrl("https://dashscope.aliyuncs.com");
        config.setTemperature(temperature);
        config.setMaxTokens(maxTokens);
        config.setConnectTimeout(connectTimeout);
        config.setReadTimeout(readTimeout);
        config.setWriteTimeout(writeTimeout);
        return config;
    }

}
