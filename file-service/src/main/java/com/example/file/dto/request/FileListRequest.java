package com.example.file.dto.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileListRequest {
    /**
     * 从令牌解析id
     */
    private Long userId;

    private Integer pageNum =1;

    private Integer pageSize =10;

    private String fileName;

    private Integer uploadStatus;

}
