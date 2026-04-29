package com.example.ai.dto.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AiRequestHistoryRequest {

    // 页码
    private Integer pageNum = 1;

    // 每页大小
    private Integer pageSize = 10;

    // 文件ID
    private Long fileId;
}
