package com.example.ai.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * AI对话的响应
 */
@Data
@Builder
public class AiChatResponse {

    private Long requestId;

    private String aiResponse;

    private String sqlQuery;

    private List<Map<String,Object>> resultData;

    private Integer resultCount;

    private Integer status;

    private String errorMessage;

    private Boolean isModificationRequest;

    private String modifiedExcelUrl;

}
