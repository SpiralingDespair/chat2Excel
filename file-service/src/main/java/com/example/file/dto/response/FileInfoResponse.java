package com.example.file.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileInfoResponse {

        private Long fileId;

        private Long userId;

        private String fileName;

        private String filePath;

        private Long fileSize;

        private String fileUrl;

        private String ossKey;

        private Integer uploadStatus;

        private String fileType;

        private String fileExtension;
}
