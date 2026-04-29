package com.example.ai.service;

import com.example.ai.config.LlmConfig;

public abstract class AbstractLlmProvider implements LlmProvider {

    protected LlmConfig config;

    public AbstractLlmProvider(LlmConfig llmConfig) {
        this.config = llmConfig;
    }

    @Override
    public String getProviderName() {
        return config.getProviderName();
    }
    @Override
    public boolean isAvailable() {
        return config!=null;
    }

}
