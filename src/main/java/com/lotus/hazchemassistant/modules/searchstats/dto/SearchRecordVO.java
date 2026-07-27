package com.lotus.hazchemassistant.modules.searchstats.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "搜索记录明细")
public class SearchRecordVO {
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "搜索记录ID（字符串，避免前端精度丢失）", type = "string")
    private Long id;
    private String resultId;
    private String queryType;
    private String queryText;
    private String productName;
    private String combinationSummary;
    private Integer componentCount;
    private String resultTitle;
    private String resultStatus;
    private String riskLevel;
    private String matchedSummary;
    private String source;
    private LocalDateTime createTime;
    private List<SearchComponentVO> components;
}
