package com.lotus.hazchemassistant.modules.searchstats.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "搜索组合成分明细")
public class SearchComponentVO {
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "成分记录ID（字符串，避免前端精度丢失）", type = "string")
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "所属搜索记录ID（字符串，避免前端精度丢失）", type = "string")
    private Long searchRecordId;
    private Integer sortNo;
    private String componentName;
    private String casNo;
    private BigDecimal contentPercent;
    private Boolean matched;
    private String statusLabel;
}
