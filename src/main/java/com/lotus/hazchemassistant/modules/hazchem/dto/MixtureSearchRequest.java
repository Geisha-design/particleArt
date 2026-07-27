package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "混合物危化品查询请求")
public class MixtureSearchRequest {

    @NotBlank(message = "请输入商品名称")
    @Size(max = 512, message = "商品名称不能超过512字")
    @Schema(description = "商品名称", example = "石油混合二甲苯")
    private String productName;

    @Valid
    @NotEmpty(message = "请至少填写一个主要成分")
    @Size(max = 6, message = "主要成分最多填写6项")
    @Schema(description = "主要成分列表，最多6项")
    private List<MixtureComponentRequest> components;
}
