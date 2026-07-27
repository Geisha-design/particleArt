package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "混合物主要成分查询项")
public class MixtureComponentRequest {

    @Size(max = 512, message = "成分名称不能超过512字")
    @Schema(description = "主要成分正式学名", example = "苯")
    private String name;

    @Size(max = 128, message = "CAS号不能超过128字")
    @Schema(description = "CAS号", example = "71-43-2")
    private String casNo;

    @DecimalMin(value = "0.0", message = "成分含量不能小于0")
    @DecimalMax(value = "100.0", message = "成分含量不能大于100")
    @Digits(integer = 3, fraction = 3, message = "成分含量最多保留3位小数")
    @Schema(description = "质量比或体积比百分含量，可选", example = "75.5")
    private BigDecimal contentPercent;
}
