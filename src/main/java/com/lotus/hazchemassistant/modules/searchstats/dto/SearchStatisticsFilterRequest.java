package com.lotus.hazchemassistant.modules.searchstats.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "搜索统计筛选条件")
public class SearchStatisticsFilterRequest {

    @Schema(description = "开始日期（包含）", example = "2026-07-01")
    private LocalDate startDate;

    @Schema(description = "结束日期（包含）", example = "2026-07-31")
    private LocalDate endDate;

    @Pattern(regexp = "^(pure|mixture)?$", message = "查询类型仅支持pure或mixture")
    @Schema(description = "查询类型：pure/mixture")
    private String queryType;

    @Pattern(regexp = "^(safe|warning|danger|unknown)?$", message = "结果状态不正确")
    @Schema(description = "结果状态：safe/warning/danger/unknown")
    private String resultStatus;

    @Size(max = 100, message = "筛选关键词不能超过100字")
    @Schema(description = "模糊匹配搜索内容、商品名称或组合内容")
    private String keyword;

    @Min(value = 1, message = "当前页不能小于1")
    @Schema(description = "当前页", example = "1")
    private long current = 1;

    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 100, message = "每页条数不能超过100")
    @Schema(description = "每页条数，最多100", example = "20")
    private long size = 20;

    @Min(value = 1, message = "热门数据条数不能小于1")
    @Max(value = 100, message = "热门数据条数不能超过100")
    @Schema(description = "热门搜索/组合返回条数，最多100", example = "10")
    private int topN = 10;
}
