package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "单质危化品查询请求")
public class PureSearchRequest {

    @NotBlank(message = "请输入商品正式学名、别名或CAS号")
    @Schema(description = "商品正式学名、别名或CAS号", example = "纯苯")
    private String keyword;
}
