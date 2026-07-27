package com.lotus.hazchemassistant.modules.searchstats.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "搜索数据统计结果")
public class SearchStatisticsOverview {
    private SearchStatisticsCountVO counts;
    private List<SearchTrendPoint> trend;
    private List<PopularSearchItem> topSearches;
    private List<PopularCombinationItem> topCombinations;
}
