package com.example.common.service;

import com.aliyun.oss.model.OSSObject;
import org.springframework.web.multipart.MultipartFile;

/**
 * 阿里云服务接口
 */
public interface OssService {
    /**
     * 上传文件到指定目录
     * @param file 文件
     * @param filePath 路径
     * @return url
     */
    String uploadFile(MultipartFile file,String filePath);

    /**
     * 根据oss key获取对象
     * @param objectKey
     * @return
     */
    OSSObject getObject(String objectKey);

    void deleteFile(String ossKey);

}
