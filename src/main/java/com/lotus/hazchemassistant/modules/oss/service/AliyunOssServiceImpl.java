package com.lotus.hazchemassistant.modules.oss.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.lotus.hazchemassistant.common.exception.BizException;
import com.lotus.hazchemassistant.common.result.ResultCode;
import com.lotus.hazchemassistant.modules.oss.config.OssProperties;
import jakarta.annotation.PreDestroy;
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

    private final OssProperties ossProperties;
    private volatile OSS ossClient;

    @Override
    public String upload(MultipartFile file, String dir) {
        String originalName = file.getOriginalFilename();
        String suffix = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf(".")) : "";
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String objectKey = String.format("%s/%s/%s%s",
                dir == null ? "doc" : dir, datePath,
                UUID.randomUUID().toString().replace("-", ""), suffix);
        OSS client = getOssClient();
        try (InputStream in = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            client.putObject(ossProperties.getBucketName(), objectKey, in, metadata);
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
        URL url = getOssClient().generatePresignedUrl(
                ossProperties.getBucketName(), objectKey, expiration);
        return url.toString();
    }

    @Override
    public void delete(String objectKey) {
        getOssClient().deleteObject(ossProperties.getBucketName(), objectKey);
    }

    @Override
    public boolean exists(String objectKey) {
        return getOssClient().doesObjectExist(ossProperties.getBucketName(), objectKey);
    }

    @PreDestroy
    public void shutdown() {
        OSS client = ossClient;
        if (client != null) {
            client.shutdown();
        }
    }

    private OSS getOssClient() {
        if (!ossProperties.isConfigured()) {
            throw new BizException("OSS 未配置，文件上传、下载和删除功能暂不可用");
        }
        OSS client = ossClient;
        if (client == null) {
            synchronized (this) {
                client = ossClient;
                if (client == null) {
                    client = new OSSClientBuilder().build(
                            ossProperties.getEndpoint(),
                            ossProperties.getAccessKeyId(),
                            ossProperties.getAccessKeySecret());
                    ossClient = client;
                }
            }
        }
        return client;
    }
}
