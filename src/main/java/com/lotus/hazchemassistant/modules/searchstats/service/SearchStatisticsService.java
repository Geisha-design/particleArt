package com.lotus.hazchemassistant.modules.searchstats.service;

import com.lotus.hazchemassistant.common.result.PageResult;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;

public interface SearchStatisticsService {

    PageResult<SearchRecordVO> records(SearchStatisticsFilterRequest request);

    SearchStatisticsOverview overview(SearchStatisticsFilterRequest request);

    byte[] export(SearchStatisticsFilterRequest request);
}
