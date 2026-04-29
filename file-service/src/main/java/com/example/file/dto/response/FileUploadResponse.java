package com.example.file.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileUploadResponse {
    /**
     * 文件id
     */
    private Long fileId;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件访问路径
     */
    private String fileUrl;

    /**
     * oss中的key
     */
    private String ossKey;

    /**
     * 上传状态
     */
    private Integer uploadStatus;
}
