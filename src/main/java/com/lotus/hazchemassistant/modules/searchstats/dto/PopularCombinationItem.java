package com.lotus.hazchemassistant.modules.searchstats.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PopularCombinationItem {
    private String productName;
    private String combinationSummary;
    private Integer componentCount;
    private long searchCount;
    private LocalDateTime lastSearchTime;
}
