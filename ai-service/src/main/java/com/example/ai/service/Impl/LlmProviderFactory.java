package com.example.ai.service.Impl;

import com.example.ai.service.LlmProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 大模型供应商的工厂类
 */
@Component
public class LlmProviderFactory {

    public final Map<String, LlmProvider> providerMap;

    public LlmProviderFactory(List<LlmProvider> providers) {
        this.providerMap = providers.stream()
                .collect(Collectors.toMap(LlmProvider::getProviderName, Function.identity(),(existing,replacement)->existing));
    }

    //获取可用提供商
    public List<LlmProvider> getAllProviders() {
        return providerMap.values().stream()
                .filter(LlmProvider::isAvailable)
                .collect(Collectors.toList());
    }

    //用来判断大模型提供商是否可用
    public boolean isProviderAvailable(String providerName) {
        LlmProvider provider = providerMap.get(providerName);
        return provider != null && provider.isAvailable();
    }

    //根据提供商名称获取大模型提供商
    public LlmProvider getProvider(String providerName) {
        return providerMap.get(providerName);
    }
}
