package com.example.file.dto.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileUploadRequest {

    /**
     * 文件目录
     */
    private String category;


}
