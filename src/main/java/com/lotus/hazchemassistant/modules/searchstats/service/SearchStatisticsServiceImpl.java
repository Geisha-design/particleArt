package com.lotus.hazchemassistant.modules.searchstats.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lotus.hazchemassistant.common.exception.BizException;
import com.lotus.hazchemassistant.common.result.PageResult;
import com.lotus.hazchemassistant.common.result.ResultCode;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularCombinationItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryComponentMapper;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchStatisticsServiceImpl implements SearchStatisticsService {

    static final int MAX_EXPORT_RECORDS = 20_000;
    private static final int COMPONENT_QUERY_BATCH_SIZE = 500;

    private final SearchQueryRecordMapper recordMapper;
    private final SearchQueryComponentMapper componentMapper;
    private final SearchReportWorkbookBuilder workbookBuilder;

    @Override
    public PageResult<SearchRecordVO> records(SearchStatisticsFilterRequest request) {
        Filter filter = normalizeFilter(request);
        IPage<SearchRecordVO> page = new Page<>(request.getCurrent(), request.getSize());
        IPage<SearchRecordVO> result = recordMapper.selectRecordPage(
                page, filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword());
        attachComponents(result.getRecords());
        return PageResult.of(result);
    }

    @Override
    public SearchStatisticsOverview overview(SearchStatisticsFilterRequest request) {
        Filter filter = normalizeFilter(request);
        SearchStatisticsOverview overview = new SearchStatisticsOverview();
        SearchStatisticsCountVO counts = recordMapper.selectCounts(
                filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword());
        overview.setCounts(counts == null ? new SearchStatisticsCountVO() : counts);
        overview.setTrend(recordMapper.selectTrend(
                filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword()));
        overview.setTopSearches(recordMapper.selectTopSearches(
                filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword(),
                request.getTopN()));
        List<PopularCombinationItem> topCombinations = "pure".equals(filter.queryType())
                ? Collections.emptyList()
                : recordMapper.selectTopCombinations(
                        filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword(),
                        request.getTopN());
        overview.setTopCombinations(topCombinations);
        return overview;
    }

    @Override
    public byte[] export(SearchStatisticsFilterRequest request) {
        Filter filter = normalizeFilter(request);
        List<SearchRecordVO> records = recordMapper.selectRecordsForExport(
                filter.startTime(), filter.endTime(), filter.queryType(), filter.resultStatus(), filter.keyword(),
                MAX_EXPORT_RECORDS + 1);
        if (records.size() > MAX_EXPORT_RECORDS) {
            throw new BizException(ResultCode.VALIDATE_FAILED.getCode(),
                    "导出记录超过20000条，请缩小日期范围或增加筛选条件");
        }
        attachComponents(records);
        return workbookBuilder.build(request, overview(request), records);
    }

    private Filter normalizeFilter(SearchStatisticsFilterRequest request) {
        if (request.getStartDate() != null && request.getEndDate() != null
                && request.getStartDate().isAfter(request.getEndDate())) {
            throw new BizException(ResultCode.VALIDATE_FAILED.getCode(), "开始日期不能晚于结束日期");
        }
        LocalDateTime startTime = request.getStartDate() == null
                ? null
                : request.getStartDate().atStartOfDay();
        LocalDateTime endTime = request.getEndDate() == null
                ? null
                : request.getEndDate().plusDays(1).atStartOfDay();
        return new Filter(startTime, endTime, trimToNull(request.getQueryType()),
                trimToNull(request.getResultStatus()), trimToNull(request.getKeyword()));
    }

    private void attachComponents(List<SearchRecordVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> mixtureRecordIds = records.stream()
                .filter(record -> "mixture".equals(record.getQueryType()))
                .map(SearchRecordVO::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<SearchComponentVO>> componentsByRecord = new HashMap<>();
        for (int start = 0; start < mixtureRecordIds.size(); start += COMPONENT_QUERY_BATCH_SIZE) {
            int end = Math.min(start + COMPONENT_QUERY_BATCH_SIZE, mixtureRecordIds.size());
            List<SearchComponentVO> batch = componentMapper.selectByRecordIds(mixtureRecordIds.subList(start, end));
            if (batch == null) continue;
            for (SearchComponentVO component : batch) {
                componentsByRecord.computeIfAbsent(component.getSearchRecordId(), ignored -> new ArrayList<>())
                        .add(component);
            }
        }
        for (SearchRecordVO record : records) {
            record.setComponents(componentsByRecord.getOrDefault(record.getId(), Collections.emptyList()));
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private record Filter(LocalDateTime startTime, LocalDateTime endTime, String queryType,
                          String resultStatus, String keyword) {
    }
}
