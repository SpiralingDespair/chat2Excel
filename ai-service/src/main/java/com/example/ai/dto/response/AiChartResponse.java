package com.example.ai.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * AI图表生成响应DTO
 */
@Data
@Builder
public class AiChartResponse {

    private String chartId;

    private String chartName;

    private String chartType;

    private String chartDescription;

    private String generateSql;

    private List<Map<String,Object>> chartData;

    private String xlabel;

    private String ylabel;

    private String chartTitle;

    private Long fileID;

    private String fileName;

}
