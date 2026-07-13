package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "危险化学品目录命中记录")
public class HazardCatalogMatch {

    @Schema(description = "目录记录ID")
    private Long id;

    @Schema(description = "目录序号")
    private Integer serialNo;

    @Schema(description = "化学品名称")
    private String chemicalName;

    @Schema(description = "别名")
    private String chemicalAlias;

    @Schema(description = "CAS号")
    private String casNo;

    @Schema(description = "参考HS编码")
    private String hsCode;

    @Schema(description = "备注")
    private String remark;
}
