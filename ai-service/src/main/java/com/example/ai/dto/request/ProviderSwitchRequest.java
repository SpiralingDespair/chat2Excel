package com.example.ai.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProviderSwitchRequest {

    @NotBlank(message = "提供商名称不能为空")
    private String providerName;
}
