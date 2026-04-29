package com.example.ai.service;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;

/**
 * 大模型相关服务接口
 */
public interface LlmService {
    //获取所有可用大模型列表
    List<Map<String,Object>> getProvidersList();

    //切换大模型提供商
    Map<String, String> switchProvider(@NotBlank(message = "提供商名称不能为空") String providerName);

    Map<String, String> getCurrentProviderName();

    String generateText(String prompt);
}
