package com.example.common.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@Component
public class FileValidationUtil {

    //文件拓展名支持列表
    private static final List<String> SUPPORT_FILE_EXTENSIONS = Arrays.asList(
            ".xls",".xlsx"
    );

    // 文件类型的支持列表
    private static final List<String> SUPPORT_FILE_TYPES = Arrays.asList(
            "application/vnd.ms-excel", //.xls
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" //.xlsx
    );

    //获取文件拓展名
    private static String getFileExtension(String fileName) {
        if( fileName == null || !fileName.contains(".") ) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }
    //检验文件格式是否支持
    public static boolean validationFileFormat(MultipartFile file) {
        if ( file == null || file.isEmpty() ) {
            return false;
        }
        //检查文件拓展名
        String extension = getFileExtension(file.getOriginalFilename());
        if ( !SUPPORT_FILE_EXTENSIONS.contains(extension) ) {
            return false;
        }
        //检查文件类型
        String contentType = file.getContentType();
        if ( !SUPPORT_FILE_TYPES.contains(contentType) ) {
            return false;
        }
        return true;
    }

    /**
     * 判断文件大小
     * @param file 文件
     * @return 是否超过50MB
     */
    public static boolean isOutOfLarge(MultipartFile file) {
        return file.getSize() <= 50*1024*1024;
    }

    public static String getContentType(String fileName) {
        String extension = fileName.substring(fileName.lastIndexOf("."));
        switch (extension) {
                case ".xlsx":
                    return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                case ".xls":
                    return "application/vnd.ms-excel";
                default:
                    return "";
        }
    }
}
