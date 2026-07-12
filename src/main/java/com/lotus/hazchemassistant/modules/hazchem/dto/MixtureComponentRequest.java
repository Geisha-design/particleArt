package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "混合物主要成分查询项")
public class MixtureComponentRequest {

    @Schema(description = "主要成分正式学名", example = "苯")
    private String name;

    @Schema(description = "CAS号", example = "71-43-2")
    private String casNo;

    @DecimalMin(value = "0.0", message = "成分含量不能小于0")
    @DecimalMax(value = "100.0", message = "成分含量不能大于100")
    @Schema(description = "质量比或体积比百分含量，可选", example = "75.5")
    private BigDecimal contentPercent;
}
