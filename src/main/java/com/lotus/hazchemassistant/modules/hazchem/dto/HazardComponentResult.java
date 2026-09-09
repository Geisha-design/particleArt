package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "混合物主要成分判定结果")
public class HazardComponentResult {

    @Schema(description = "主要成分名称")
    private String name;

    @Schema(description = "CAS号")
    private String casNo;

    @Schema(description = "质量比或体积比百分含量")
    private BigDecimal contentPercent;

    @Schema(description = "前端展示标签", example = "已列入目录")
    private String statusLabel;

    @Schema(description = "前端标签颜色类型: blue/green/orange/red", example = "orange")
    private String statusType;

    @Schema(description = "命中的目录说明")
    private String matchedCatalog;

    @Schema(description = "命中的危险化学品目录记录")
    private List<HazardCatalogMatch> catalogMatches;
}
