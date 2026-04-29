package com.example.file.dto.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExcelPreviewRequest {

    private Integer page=1;

    private Integer pageSize=20;

    private Integer sheetIndex;
}
