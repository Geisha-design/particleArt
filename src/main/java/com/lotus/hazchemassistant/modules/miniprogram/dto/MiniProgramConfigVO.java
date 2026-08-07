package com.lotus.hazchemassistant.modules.miniprogram.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "小程序公开配置")
public class MiniProgramConfigVO {

    @Schema(description = "是否在首页显示测试版本标识", example = "false")
    private boolean showTestVersion;
}
