package com.lotus.hazchemassistant.modules.searchstats.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PopularSearchItem {
    private String queryType;
    private String queryText;
    private long searchCount;
    private LocalDateTime lastSearchTime;
}
