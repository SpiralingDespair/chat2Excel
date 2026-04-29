package com.example.mcp.config;
//webClient 用于HTTP客户端调用

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebConfigClient {

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
