package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardComponentResult;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureComponentRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryComponent;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryRecord;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryComponentMapper;
import com.lotus.hazchemassistant.modules.searchstats.mapper.SearchQueryRecordMapper;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchQueryRecordingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class SearchQueryRecordingServiceImplTest {

    private SearchQueryRecordMapper recordMapper;
    private SearchQueryComponentMapper componentMapper;
    private SearchQueryRecordingServiceImpl service;

    @BeforeEach
    void setUp() {
        recordMapper = mock(SearchQueryRecordMapper.class);
        componentMapper = mock(SearchQueryComponentMapper.class);
        AtomicLong id = new AtomicLong(100);
        doAnswer(invocation -> {
            SearchQueryRecord record = invocation.getArgument(0);
            record.setId(id.incrementAndGet());
            return 1;
        }).when(recordMapper).insert(any(SearchQueryRecord.class));
        service = new SearchQueryRecordingServiceImpl(recordMapper, componentMapper);
    }

    @Test
    void pureSearchNormalizesWhitespaceAndCaseForAggregation() {
        PureSearchRequest first = new PureSearchRequest();
        first.setKeyword(" EPS ");
        PureSearchRequest second = new PureSearchRequest();
        second.setKeyword("eps");

        service.recordPure(first, decision("pure-1", "pure", null));
        service.recordPure(second, decision("pure-2", "pure", null));

        ArgumentCaptor<SearchQueryRecord> captor = ArgumentCaptor.forClass(SearchQueryRecord.class);
        verify(recordMapper, times(2)).insert(captor.capture());
        assertEquals("eps", captor.getAllValues().get(0).getNormalizedQueryText());
        assertEquals(captor.getAllValues().get(0).getSearchKeyHash(),
                captor.getAllValues().get(1).getSearchKeyHash());
    }

    @Test
    void mixtureHashIgnoresComponentInputOrderAndPersistsDetails() {
        MixtureComponentRequest ethanol = component("乙醇", "64-17-5", "70");
        MixtureComponentRequest water = component("水", "7732-18-5", "30");
        MixtureSearchRequest first = mixture("清洗剂", List.of(ethanol, water));
        MixtureSearchRequest reordered = mixture(" 清 洗 剂 ", List.of(water, ethanol));
        List<HazardComponentResult> firstResults = List.of(result("已列入目录"), result("未命中目录"));
        List<HazardComponentResult> reorderedResults = List.of(result("未命中目录"), result("已列入目录"));

        service.recordMixture(first, decision("mix-1", "mixture", firstResults));
        service.recordMixture(reordered, decision("mix-2", "mixture", reorderedResults));

        ArgumentCaptor<SearchQueryRecord> recordCaptor = ArgumentCaptor.forClass(SearchQueryRecord.class);
        verify(recordMapper, times(2)).insert(recordCaptor.capture());
        List<SearchQueryRecord> records = recordCaptor.getAllValues();
        assertEquals(records.get(0).getSearchKeyHash(), records.get(1).getSearchKeyHash());
        assertEquals(2, records.get(0).getComponentCount());
        assertEquals("乙醇（CAS：64-17-5，70%） + 水（CAS：7732-18-5，30%）",
                records.get(0).getCombinationSummary());

        ArgumentCaptor<SearchQueryComponent> componentCaptor = ArgumentCaptor.forClass(SearchQueryComponent.class);
        verify(componentMapper, times(4)).insert(componentCaptor.capture());
        SearchQueryComponent saved = componentCaptor.getAllValues().get(0);
        assertNotNull(saved.getSearchRecordId());
        assertEquals(1, saved.getSortNo());
        assertEquals(new BigDecimal("70"), saved.getContentPercent());
        assertEquals(true, saved.getMatched());
    }

    private HazardDecision decision(String id, String type, List<HazardComponentResult> components) {
        HazardDecision decision = new HazardDecision();
        decision.setId(id);
        decision.setType(type);
        decision.setTitle("测试结果");
        decision.setStatus("danger");
        decision.setRiskLevel("高风险");
        decision.setMatchedCatalog("命中目录");
        decision.setComponents(components);
        return decision;
    }

    private MixtureComponentRequest component(String name, String casNo, String percent) {
        MixtureComponentRequest component = new MixtureComponentRequest();
        component.setName(name);
        component.setCasNo(casNo);
        component.setContentPercent(new BigDecimal(percent));
        return component;
    }

    private MixtureSearchRequest mixture(String productName, List<MixtureComponentRequest> components) {
        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName(productName);
        request.setComponents(components);
        return request;
    }

    private HazardComponentResult result(String statusLabel) {
        HazardComponentResult result = new HazardComponentResult();
        result.setStatusLabel(statusLabel);
        return result;
    }
}
