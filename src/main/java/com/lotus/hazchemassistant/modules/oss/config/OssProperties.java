package com.lotus.hazchemassistant.modules.oss.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 阿里云 OSS 配置属性，映射 app.oss.*
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.oss")
public class OssProperties {

    /** 服务 endpoint，如 oss-cn-hangzhou.aliyuncs.com */
    private String endpoint;

    private String accessKeyId;

    private String accessKeySecret;

    /** 存储桶名称 */
    private String bucketName;

    /** 访问域名前缀（CDN/自定义域名），用于拼接对象访问 URL */
    private String urlPrefix;

    /** 预签名下载 URL 有效期（秒） */
    private long presignExpireSeconds = 3600;

    public boolean isConfigured() {
        return StringUtils.hasText(endpoint)
                && StringUtils.hasText(accessKeyId)
                && StringUtils.hasText(accessKeySecret)
                && StringUtils.hasText(bucketName);
    }
}
