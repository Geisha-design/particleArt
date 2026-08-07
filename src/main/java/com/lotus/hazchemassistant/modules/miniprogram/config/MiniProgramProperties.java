package com.lotus.hazchemassistant.modules.miniprogram.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 小程序公开配置，映射 app.miniprogram.*。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.miniprogram")
public class MiniProgramProperties {

    /** 是否在小程序首页显示“测试版本”。 */
    private boolean showTestVersion = false;
}
