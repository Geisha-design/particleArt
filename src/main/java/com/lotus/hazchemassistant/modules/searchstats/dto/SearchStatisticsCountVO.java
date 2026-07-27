package com.lotus.hazchemassistant.modules.searchstats.dto;

import lombok.Data;

@Data
public class SearchStatisticsCountVO {
    private long totalSearches;
    private long pureSearches;
    private long mixtureSearches;
    private long dangerSearches;
    private long warningSearches;
    private long safeSearches;
    private long unknownSearches;
    private long uniqueSearches;
    private long uniqueCombinations;
}
