package com.lotus.hazchemassistant.modules.searchstats.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class SearchTrendPoint {
    private LocalDate date;
    private long totalCount;
    private long pureCount;
    private long mixtureCount;
}
