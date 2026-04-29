package com.example.file.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class ExcelPreviewResponse {

    private ExcelInfo excelInfo;

    private List<SheetInfo> sheets;

    private Integer currentSheetIndex;

    private List<ColumnHeader> headers;

    private List<Map<String,Object>> dataRows;

    private PaginationInfo paginationInfo;

    @Data
    @Builder
    public static class ExcelInfo{
        private Long fileId;

        private String fileName;

        private Long fileSize;
        //总行数
        private Long totalRows;
        //总列数
        private Long totalColumns;
    }

    @Data
    @Builder
    public static class SheetInfo{

        private Integer sheetIndex;

        private String sheetName;

        private String tableName;

        private Long totalRows;
        //总列数
        private Long totalColumns;

    }

    @Data
    @Builder
    public static class ColumnHeader{
        //数据库字段名
        private String dbFieldName;

        //原始excel列明
        private String originalHeader;

    }

    @Data
    @Builder
    public static class PaginationInfo{
        //当前页
        private Integer currentPage;
        //每页的大小
        private Integer pageSize;
        //总页数
        private Long totalPages;
        //总记录数
        private Long totalRecords;
        //总列数
        private Long totalColumns;
        //是否又下一页
        private Boolean hasNext;
        //是否有上一页
        private Boolean hasPrevious;
    }
}
