package com.lotus.hazchemassistant.modules.oss.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * OSS 存储服务抽象，便于后续切换底层实现
 */
public interface OssService {

    /**
     * 上传文件，返回对象 key
     */
    String upload(MultipartFile file, String dir);

    /**
     * 生成预签名下载/访问 URL（有时效）
     */
    String generatePresignedUrl(String objectKey);

    /**
     * 删除对象
     */
    void delete(String objectKey);

    /**
     * 判断对象是否存在
     */
    boolean exists(String objectKey);
}
