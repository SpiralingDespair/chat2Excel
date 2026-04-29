package com.example.file.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.file.dto.request.FileDeleteRequest;
import com.example.file.dto.request.FileListRequest;
import com.example.file.dto.request.FileUploadRequest;
import com.example.file.dto.response.ExcelPreviewResponse;
import com.example.file.dto.response.FileInfoResponse;
import com.example.file.dto.response.FileUploadResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

public interface FilesService {

    FileUploadResponse upload(MultipartFile file, FileUploadRequest request,Long userId);

    IPage<FileInfoResponse> list(FileListRequest request);

    //userId:只允许下载自己上传的文件
    void downloadFile(Long fileId, HttpServletResponse response,Long userId);

    ExcelPreviewResponse previewExcel(Long fileId,Long userId,Integer page,Integer pageSize,Integer sheetIndex);

    ExcelPreviewResponse.ExcelInfo getExcelInfo(Long fileId);

    boolean restoreFileData(Long fileId,Long userId);

    Boolean deleteFiles(FileDeleteRequest request, Long userId);
}
