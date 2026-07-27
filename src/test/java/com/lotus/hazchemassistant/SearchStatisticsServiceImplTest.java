package com.lotus.hazchemassistant;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lotus.hazchemassistant.common.exception.BizException;
import com.lotus.hazchemassistant.common.result.PageResult;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularSearchItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryComponentMapper;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryRecordMapper;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchReportWorkbookBuilder;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchStatisticsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchStatisticsServiceImplTest {

    private SearchQueryRecordMapper recordMapper;
    private SearchQueryComponentMapper componentMapper;
    private SearchReportWorkbookBuilder workbookBuilder;
    private SearchStatisticsServiceImpl service;

    @BeforeEach
    void setUp() {
        recordMapper = mock(SearchQueryRecordMapper.class);
        componentMapper = mock(SearchQueryComponentMapper.class);
        workbookBuilder = mock(SearchReportWorkbookBuilder.class);
        service = new SearchStatisticsServiceImpl(recordMapper, componentMapper, workbookBuilder);
    }

    @Test
    void recordsUsesInclusiveDatesAndAttachesMixtureComponents() {
        SearchStatisticsFilterRequest request = new SearchStatisticsFilterRequest();
        request.setStartDate(LocalDate.of(2026, 7, 1));
        request.setEndDate(LocalDate.of(2026, 7, 31));
        request.setQueryType(" mixture ");
        request.setKeyword(" 乙醇 ");
        request.setCurrent(2);
        request.setSize(10);

        SearchRecordVO record = new SearchRecordVO();
        record.setId(101L);
        record.setQueryType("mixture");
        Page<SearchRecordVO> mapperPage = new Page<>(2, 10, 1);
        mapperPage.setRecords(List.of(record));
        when(recordMapper.selectRecordPage(any(), any(), any(), anyString(), isNull(), anyString()))
                .thenReturn(mapperPage);

        SearchComponentVO component = new SearchComponentVO();
        component.setSearchRecordId(101L);
        component.setSortNo(1);
        when(componentMapper.selectByRecordIds(List.of(101L))).thenReturn(List.of(component));

        PageResult<SearchRecordVO> result = service.records(request);

        assertEquals(2, result.getCurrent());
        assertEquals(1, result.getRecords().size());
        assertEquals(List.of(component), result.getRecords().get(0).getComponents());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<IPage<SearchRecordVO>> pageCaptor = ArgumentCaptor.forClass(IPage.class);
        ArgumentCaptor<LocalDateTime> startCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(recordMapper).selectRecordPage(
                pageCaptor.capture(), startCaptor.capture(), endCaptor.capture(),
                org.mockito.ArgumentMatchers.eq("mixture"), isNull(),
                org.mockito.ArgumentMatchers.eq("乙醇"));
        assertEquals(2, pageCaptor.getValue().getCurrent());
        assertEquals(LocalDateTime.of(2026, 7, 1, 0, 0), startCaptor.getValue());
        assertEquals(LocalDateTime.of(2026, 8, 1, 0, 0), endCaptor.getValue());
    }

    @Test
    void overviewSkipsCombinationRankingForPureSearches() {
        SearchStatisticsFilterRequest request = new SearchStatisticsFilterRequest();
        request.setQueryType("pure");
        request.setTopN(5);
        SearchStatisticsCountVO counts = new SearchStatisticsCountVO();
        counts.setTotalSearches(3);
        when(recordMapper.selectCounts(isNull(), isNull(), anyString(), isNull(), isNull()))
                .thenReturn(counts);
        when(recordMapper.selectTrend(isNull(), isNull(), anyString(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(recordMapper.selectTopSearches(isNull(), isNull(), anyString(), isNull(), isNull(), anyInt()))
                .thenReturn(List.of(new PopularSearchItem()));

        SearchStatisticsOverview overview = service.overview(request);

        assertEquals(3, overview.getCounts().getTotalSearches());
        assertEquals(1, overview.getTopSearches().size());
        assertEquals(Collections.emptyList(), overview.getTopCombinations());
        verify(recordMapper, never()).selectTopCombinations(any(), any(), any(), any(), any(), anyInt());
    }

    @Test
    void rejectsAnInvertedDateRangeBeforeQueryingDatabase() {
        SearchStatisticsFilterRequest request = new SearchStatisticsFilterRequest();
        request.setStartDate(LocalDate.of(2026, 8, 1));
        request.setEndDate(LocalDate.of(2026, 7, 31));

        BizException exception = assertThrows(BizException.class, () -> service.overview(request));

        assertEquals("开始日期不能晚于结束日期", exception.getMessage());
        verify(recordMapper, never()).selectCounts(any(), any(), any(), any(), any());
    }

    @Test
    void rejectsExportsAboveTheConfiguredLimit() {
        SearchStatisticsFilterRequest request = new SearchStatisticsFilterRequest();
        List<SearchRecordVO> tooManyRecords = new ArrayList<>(20_001);
        for (int index = 0; index < 20_001; index++) {
            tooManyRecords.add(new SearchRecordVO());
        }
        when(recordMapper.selectRecordsForExport(isNull(), isNull(), isNull(), isNull(), isNull(), anyInt()))
                .thenReturn(tooManyRecords);

        BizException exception = assertThrows(BizException.class, () -> service.export(request));

        assertEquals("导出记录超过20000条，请缩小日期范围或增加筛选条件", exception.getMessage());
        verify(workbookBuilder, never()).build(any(), any(), any());
    }
}
