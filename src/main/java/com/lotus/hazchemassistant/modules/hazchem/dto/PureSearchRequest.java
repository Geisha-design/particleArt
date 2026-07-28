package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "纯净物危化品查询请求")
public class PureSearchRequest {

    @NotBlank(message = "请输入商品正式学名、别名或CAS号")
    @Size(max = 512, message = "查询内容不能超过512字")
    @Schema(description = "商品正式学名、别名或CAS号", example = "纯苯")
    private String keyword;

    @Positive(message = "目录记录ID必须为正整数")
    @Schema(description = "从品名联想列表中选择的目录记录ID", example = "1024")
    private Long catalogId;
}
