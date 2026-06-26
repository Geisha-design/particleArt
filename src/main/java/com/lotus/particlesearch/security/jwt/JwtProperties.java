package com.lotus.particlesearch.security.jwt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置属性，映射 app.jwt.*
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** 签名密钥（至少 32 字节，生产用环境变量注入） */
    private String secret;

    /** access token 有效期（分钟） */
    private long accessExpireMinutes = 120;

    /** refresh token 有效期（天） */
    private long refreshExpireDays = 7;

    /** 请求头名称 */
    private String header = "Authorization";

    /** token 前缀 */
    private String tokenPrefix = "Bearer ";
}
