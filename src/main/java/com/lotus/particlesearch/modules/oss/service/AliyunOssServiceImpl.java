package com.lotus.particlesearch.modules.oss.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.lotus.particlesearch.common.exception.BizException;
import com.lotus.particlesearch.common.result.ResultCode;
import com.lotus.particlesearch.modules.oss.config.OssProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.UUID;

/**
 * 阿里云 OSS 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyunOssServiceImpl implements OssService {

    private final OSS ossClient;
    private final OssProperties ossProperties;

    @Override
    public String upload(MultipartFile file, String dir) {
        String originalName = file.getOriginalFilename();
        String suffix = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf(".")) : "";
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String objectKey = String.format("%s/%s/%s%s",
                dir == null ? "doc" : dir, datePath,
                UUID.randomUUID().toString().replace("-", ""), suffix);
        try (InputStream in = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            ossClient.putObject(ossProperties.getBucketName(), objectKey, in, metadata);
            return objectKey;
        } catch (IOException e) {
            log.error("OSS 上传失败", e);
            throw new BizException(ResultCode.FILE_UPLOAD_ERROR);
        }
    }

    @Override
    public String generatePresignedUrl(String objectKey) {
        Date expiration = new Date(System.currentTimeMillis()
                + ossProperties.getPresignExpireSeconds() * 1000);
        URL url = ossClient.generatePresignedUrl(
                ossProperties.getBucketName(), objectKey, expiration);
        return url.toString();
    }

    @Override
    public void delete(String objectKey) {
        ossClient.deleteObject(ossProperties.getBucketName(), objectKey);
    }

    @Override
    public boolean exists(String objectKey) {
        return ossClient.doesObjectExist(ossProperties.getBucketName(), objectKey);
    }
}
