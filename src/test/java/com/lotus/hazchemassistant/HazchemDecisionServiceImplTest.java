package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureComponentRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.entity.HazardousChemicalCatalog;
import com.lotus.hazchemassistant.modules.hazchem.mapper.HazardousChemicalCatalogMapper;
import com.lotus.hazchemassistant.modules.hazchem.mapper.ImportDangerousChemicalSampleMapper;
import com.lotus.hazchemassistant.modules.hazchem.service.HazchemDecisionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HazchemDecisionServiceImplTest {

    private HazardousChemicalCatalogMapper catalogMapper;
    private ImportDangerousChemicalSampleMapper importSampleMapper;
    private HazchemDecisionServiceImpl service;

    @BeforeEach
    void setUp() {
        catalogMapper = mock(HazardousChemicalCatalogMapper.class);
        importSampleMapper = mock(ImportDangerousChemicalSampleMapper.class);
        service = new HazchemDecisionServiceImpl(catalogMapper, importSampleMapper);
    }

    @Test
    void pureCatalogHitDoesNotQueryImportDeclarations() {
        HazardousChemicalCatalog match = new HazardousChemicalCatalog();
        match.setChemicalName("苯");
        match.setCasNo("71-43-2");
        when(catalogMapper.findExactMatches(eq("苯"), isNull(), eq(20)))
                .thenReturn(List.of(match));

        HazardDecision decision = service.searchPure(pureRequest("苯"));

        assertEquals("danger", decision.getStatus());
        assertEquals("已列入目录", decision.getRiskLevel());
        assertEquals("该商品已被列入《危险化学品目录》，请按照要求规范申报", decision.getConclusion());
        verify(importSampleMapper, never()).countByProductName(any());
    }

    @Test
    void pureDieselCatalogHitReturnsNameWithoutFlashPointQualifier() {
        String storedName = "柴油[闭杯闪点≤60℃]";
        HazardousChemicalCatalog diesel = new HazardousChemicalCatalog();
        diesel.setSerialNo(1674);
        diesel.setChemicalName(storedName);
        when(catalogMapper.findExactMatches(eq("柴油"), isNull(), eq(20)))
                .thenReturn(List.of(diesel));

        HazardDecision decision = service.searchPure(pureRequest("柴油"));

        assertEquals("柴油", decision.getTitle());
        assertEquals("柴油", decision.getCatalogMatch().getChemicalName());
        assertEquals(1674, decision.getCatalogMatch().getSerialNo());
        assertEquals("目录序号1674：柴油", decision.getMatchedCatalog());
        assertEquals("已列入目录", decision.getRiskLevel());
        assertEquals(storedName, diesel.getChemicalName());
    }

    @Test
    void pureCatalogMissUsesExactProductNameImportDeclarationMatch() {
        when(catalogMapper.findExactMatches(eq("测试商品"), isNull(), eq(20)))
                .thenReturn(List.of());
        when(importSampleMapper.countByProductName("测试商品")).thenReturn(3);

        HazardDecision decision = service.searchPure(pureRequest(" 测试 商品 "));

        assertEquals("danger", decision.getStatus());
        assertEquals("涉危风险较高", decision.getRiskLevel());
        assertEquals("该商品涉危风险较高，请按照要求规范申报。", decision.getConclusion());
        assertEquals("未命中《危险化学品目录》；商品名称命中历年进口报关单数据3条", decision.getMatchedCatalog());
        verify(importSampleMapper).countByProductName("测试商品");
    }

    @Test
    void pureReturnsUnknownWhenCatalogAndImportDeclarationsMiss() {
        when(catalogMapper.findExactMatches(eq("普通商品"), isNull(), eq(20)))
                .thenReturn(List.of());

        HazardDecision decision = service.searchPure(pureRequest("普通商品"));

        assertEquals("unknown", decision.getStatus());
        assertEquals("未命中数据库", decision.getRiskLevel());
        assertEquals("未找到相关资料", decision.getConclusion());
        assertEquals("未命中《危险化学品目录》及历年进口报关单数据", decision.getMatchedCatalog());
    }

    @Test
    void pureMapsExpandablePolystyreneDescriptionToCatalogEntry() {
        when(catalogMapper.findExactMatches(any(), nullable(String.class), anyInt()))
                .thenReturn(List.of(expandablePolystyreneCatalogMatch()));

        HazardDecision decision = service.searchPure(pureRequest("白色可发泡级聚苯乙烯颗粒"));

        assertExpandablePolystyreneHit(decision);
        verify(catalogMapper).findExactMatches(eq("聚苯乙烯珠体"), isNull(), eq(20));
    }

    @Test
    void pureMapsEpsToCatalogEntryIgnoringCase() {
        when(catalogMapper.findExactMatches(any(), nullable(String.class), anyInt()))
                .thenReturn(List.of(expandablePolystyreneCatalogMatch()));

        for (String keyword : List.of("EPS", "eps", "Eps")) {
            assertExpandablePolystyreneHit(service.searchPure(pureRequest(keyword)));
        }

        verify(catalogMapper, times(3)).findExactMatches(eq("聚苯乙烯珠体"), isNull(), eq(20));
    }

    @Test
    void pureSearchDoesNotUseFirstContainmentSuggestionAsTheResult() {
        HazardousChemicalCatalog containmentSuggestion = new HazardousChemicalCatalog();
        containmentSuggestion.setId(39L);
        containmentSuggestion.setChemicalName("八氟环丁烷");
        HazardousChemicalCatalog exactAliasMatch = new HazardousChemicalCatalog();
        exactAliasMatch.setId(2778L);
        exactAliasMatch.setChemicalName("正丁烷");
        exactAliasMatch.setChemicalAlias("丁烷");
        exactAliasMatch.setCasNo("106-97-8");
        when(catalogMapper.findChineseNameOrAliasContains("丁烷"))
                .thenReturn(List.of(containmentSuggestion));
        when(catalogMapper.findExactMatches(eq("丁烷"), isNull(), eq(20)))
                .thenReturn(List.of(exactAliasMatch));

        HazardDecision decision = service.searchPure(pureRequest("丁烷"));

        assertEquals("正丁烷", decision.getTitle());
        assertEquals("danger", decision.getStatus());
        assertEquals("正丁烷", decision.getCatalogMatch().getChemicalName());
        assertEquals("106-97-8", decision.getCasNo());
        verify(catalogMapper, never()).findChineseNameOrAliasContains("丁烷");
    }

    @Test
    void pureSuggestionsReturnEveryChineseNameContainmentMatch() {
        HazardousChemicalCatalog first = new HazardousChemicalCatalog();
        first.setId(10L);
        first.setChemicalName("无水甲醇");
        first.setCasNo("67-56-1");
        HazardousChemicalCatalog second = new HazardousChemicalCatalog();
        second.setId(11L);
        second.setChemicalName("甲醇溶液");
        second.setCasNo("67-56-1");
        when(catalogMapper.findChineseNameOrAliasContains("甲醇")).thenReturn(List.of(first, second));

        var suggestions = service.suggestPureCatalog("甲醇");

        assertEquals(2, suggestions.size());
        assertEquals("无水甲醇", suggestions.get(0).getChemicalName());
        assertEquals("甲醇溶液", suggestions.get(1).getChemicalName());
        verify(catalogMapper).findChineseNameOrAliasContains("甲醇");
    }

    @Test
    void pureSuggestionsKeepMapperRelevanceOrderWithExactAliasFirst() {
        HazardousChemicalCatalog exactAliasMatch = new HazardousChemicalCatalog();
        exactAliasMatch.setId(2778L);
        exactAliasMatch.setChemicalName("正丁烷");
        exactAliasMatch.setChemicalAlias("丁烷");
        exactAliasMatch.setCasNo("106-97-8");
        HazardousChemicalCatalog containmentMatch = new HazardousChemicalCatalog();
        containmentMatch.setId(39L);
        containmentMatch.setChemicalName("八氟环丁烷");
        containmentMatch.setCasNo("115-25-3");
        when(catalogMapper.findChineseNameOrAliasContains("丁烷"))
                .thenReturn(List.of(exactAliasMatch, containmentMatch));

        var suggestions = service.suggestPureCatalog("丁烷");

        assertEquals("正丁烷", suggestions.get(0).getChemicalName());
        assertEquals("丁烷", suggestions.get(0).getChemicalAlias());
        assertEquals("八氟环丁烷", suggestions.get(1).getChemicalName());
    }

    @Test
    void pureSuggestionsReturnStandardNameWhenChineseAliasContainsKeyword() {
        HazardousChemicalCatalog match = new HazardousChemicalCatalog();
        match.setId(60L);
        match.setChemicalName("苯酚");
        match.setChemicalAlias("酚；石炭酸");
        match.setCasNo("108-95-2");
        when(catalogMapper.findChineseNameOrAliasContains("石炭")).thenReturn(List.of(match));

        var suggestions = service.suggestPureCatalog("石炭");

        assertEquals(1, suggestions.size());
        assertEquals("苯酚", suggestions.get(0).getChemicalName());
        assertEquals("石炭酸", suggestions.get(0).getChemicalAlias().split("；")[1]);
        verify(catalogMapper).findChineseNameOrAliasContains("石炭");
    }

    @Test
    void pureSuggestionsDoNotFuzzyMatchEnglishOrNumbers() {
        assertEquals(List.of(), service.suggestPureCatalog("methanol"));
        assertEquals(List.of(), service.suggestPureCatalog("67-56-1"));

        verifyNoInteractions(catalogMapper);
    }

    @Test
    void selectedCatalogRecordLoadsThatExactArchive() {
        HazardousChemicalCatalog selected = new HazardousChemicalCatalog();
        selected.setId(42L);
        selected.setChemicalName("无水甲醇");
        selected.setCasNo("67-56-1");
        selected.setHscode("2905110000");
        when(catalogMapper.selectById(42L)).thenReturn(selected);
        PureSearchRequest request = pureRequest("甲醇");
        request.setCatalogId(42L);

        HazardDecision decision = service.searchPure(request);

        assertEquals("无水甲醇", decision.getTitle());
        assertEquals("67-56-1", decision.getCasNo());
        assertEquals("无水甲醇", decision.getCatalogMatch().getChemicalName());
        assertEquals("67-56-1", decision.getCatalogMatch().getCasNo());
        verify(catalogMapper).selectById(42L);
        verify(importSampleMapper, never()).countByProductName(any());
    }

    @Test
    void mixtureExactStandardProductNameTakesPriorityAndSkipsLowerRules() {
        HazardousChemicalCatalog match = catalogMatch("苯", "71-43-2");
        when(catalogMapper.findByExactStandardName("苯", 20)).thenReturn(List.of(match));
        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName(" 苯 ");

        HazardDecision decision = service.searchMixture(request);

        assertEquals("danger", decision.getStatus());
        assertEquals("已列入目录", decision.getRiskLevel());
        assertEquals("该商品已被列入《危险化学品目录》，请按照要求规范申报", decision.getConclusion());
        assertEquals("苯", decision.getCatalogMatch().getChemicalName());
        assertNull(decision.getComponents());
        verify(catalogMapper, never()).findExactMatches(any(), any(), anyInt());
        verifyNoInteractions(importSampleMapper);
    }

    @Test
    void mixture2828CommonProductTakesPriorityOverImportAndComponents() {
        when(catalogMapper.findByExactStandardName("涂料用稀释剂", 20)).thenReturn(List.of());
        when(importSampleMapper.countByProductName("涂料用稀释剂")).thenReturn(3);

        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName(" 涂料用稀释剂 ");
        request.setComponents(null);

        HazardDecision decision = service.searchMixture(request);

        assertEquals("warning", decision.getStatus());
        assertEquals("第2828项常见商品", decision.getRiskLevel());
        assertEquals("该商品名称属于《危险化学品目录》2828项常见商品，《危险化学品目录》序号2828是类属条目，化学品只要满足《危险化学品目录》中序号第2828项闪点判定标准即属于第2828项危险化学品。",
                decision.getConclusion());
        assertEquals("涂料用稀释剂", decision.getTitle());
        assertEquals(2828, decision.getCatalogMatch().getSerialNo());
        assertEquals("《危险化学品目录》序号2828常见商品清单", decision.getSource());
        verify(importSampleMapper, never()).countByProductName(any());
        verify(catalogMapper, never()).findExactMatches(any(), any(), anyInt());
    }

    @Test
    void mixture2828AliasIsMatchedAsTheCanonicalCommonProduct() {
        when(catalogMapper.findByExactStandardName("天那水", 20)).thenReturn(List.of());

        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName("天那水");
        request.setComponents(List.of());

        HazardDecision decision = service.searchMixture(request);

        assertEquals("香蕉水", decision.getTitle());
        assertEquals(2828, decision.getCatalogMatch().getSerialNo());
        assertEquals("天那水", decision.getCatalogMatch().getChemicalAlias());
        verifyNoInteractions(importSampleMapper);
    }

    @Test
    void mixtureDeclarationAndComponentHitReturnsHighRiskConclusion() {
        when(importSampleMapper.countByProductName("测试商品")).thenReturn(2);
        when(importSampleMapper.findDistinctProductNamesByProductNameOrHsCode(
                "测试商品", null, 20)).thenReturn(List.of("测试商品"));
        when(catalogMapper.findExactMatches(eq("苯"), isNull(), eq(20)))
                .thenReturn(List.of(catalogMatch("苯", "71-43-2")));

        HazardDecision decision = service.searchMixture(mixtureRequest("苯"));

        assertMixtureHighRisk(decision);
        assertEquals("主商品名称命中历年进口报关单数据2条；主要成分1/1项命中《危险化学品目录》",
                decision.getMatchedCatalog());
    }

    @Test
    void mixtureDeclarationHitAndComponentMissReturnsHighRiskConclusion() {
        when(importSampleMapper.countByProductName("测试商品")).thenReturn(1);
        when(importSampleMapper.findDistinctProductNamesByProductNameOrHsCode(
                "测试商品", null, 20)).thenReturn(List.of("测试商品"));

        HazardDecision decision = service.searchMixture(mixtureRequest("自定义成分"));

        assertMixtureHighRisk(decision);
        assertEquals("主商品名称命中历年进口报关单数据1条；主要成分未命中《危险化学品目录》",
                decision.getMatchedCatalog());
    }

    @Test
    void mixtureDeclarationMissAndComponentHitReturnsHighRiskConclusion() {
        when(catalogMapper.findExactMatches(eq("苯"), isNull(), eq(20)))
                .thenReturn(List.of(catalogMatch("苯", "71-43-2")));

        HazardDecision decision = service.searchMixture(mixtureRequest("苯"));

        assertMixtureHighRisk(decision);
        assertEquals("主商品名称未命中历年进口报关单数据；主要成分1/1项命中《危险化学品目录》",
                decision.getMatchedCatalog());
    }

    @Test
    void mixtureCatalogDeclarationAndComponentMissReturnsFallbackConclusion() {
        HazardDecision decision = service.searchMixture(mixtureRequest("自定义成分"));

        assertEquals("unknown", decision.getStatus());
        assertEquals("未命中数据库", decision.getRiskLevel());
        assertEquals("未在数据库找到相关资料。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式危险特性分类鉴别报告",
                decision.getConclusion());
        assertEquals("主商品名称未命中历年进口报关单数据；主要成分未命中《危险化学品目录》",
                decision.getMatchedCatalog());
    }

    @Test
    void mixtureUsesQualifiedCatalogNameWhenComponentMatches() {
        HazardousChemicalCatalog match = new HazardousChemicalCatalog();
        match.setChemicalName("叠氮化铅[含水或水加乙醇≥20%]");
        match.setCasNo("13424-46-9");
        when(catalogMapper.findExactMatches(any(), any(), anyInt())).thenReturn(List.of(match));

        HazardDecision decision = service.searchMixture(mixtureRequest("叠氮化铅"));

        assertEquals("含水或水加乙醇≥20%的叠氮化铅", decision.getComponents().get(0).getName());
        assertEquals("13424-46-9", decision.getComponents().get(0).getCasNo());
    }

    @Test
    void mixtureMapsExpandablePolystyreneDescriptionToCatalogEntry() {
        when(catalogMapper.findExactMatches(any(), any(), anyInt()))
                .thenReturn(List.of(expandablePolystyreneCatalogMatch()));

        HazardDecision decision = service.searchMixture(
                mixtureRequest("白色可发泡级聚苯乙烯颗粒"));

        assertExpandablePolystyreneComponentHit(decision);
        verify(catalogMapper).findExactMatches(eq("聚苯乙烯珠体"), isNull(), eq(20));
    }

    @Test
    void mixtureMapsEpsComponentToCatalogEntryIgnoringCase() {
        when(catalogMapper.findExactMatches(any(), any(), anyInt()))
                .thenReturn(List.of(expandablePolystyreneCatalogMatch()));

        for (String keyword : List.of("EPS", "eps", "Eps")) {
            assertExpandablePolystyreneComponentHit(service.searchMixture(mixtureRequest(keyword)));
        }

        verify(catalogMapper, times(3)).findExactMatches(eq("聚苯乙烯珠体"), isNull(), eq(20));
    }

    @Test
    void mixtureKeepsEnteredNameWhenComponentDoesNotMatch() {
        when(catalogMapper.findExactMatches(any(), any(), anyInt())).thenReturn(List.of());

        HazardDecision decision = service.searchMixture(mixtureRequest("自定义成分"));

        assertEquals("自定义成分", decision.getComponents().get(0).getName());
        assertNull(decision.getComponents().get(0).getCasNo());
        assertEquals("未命中目录", decision.getComponents().get(0).getStatusLabel());
        assertEquals("blue", decision.getComponents().get(0).getStatusType());
    }

    private MixtureSearchRequest mixtureRequest(String componentName) {
        MixtureComponentRequest component = new MixtureComponentRequest();
        component.setName(componentName);

        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName("测试商品");
        request.setComponents(List.of(component));
        return request;
    }

    private HazardousChemicalCatalog expandablePolystyreneCatalogMatch() {
        HazardousChemicalCatalog match = new HazardousChemicalCatalog();
        match.setSerialNo(1228);
        match.setChemicalName("聚苯乙烯珠体[可发性的]");
        return match;
    }

    private HazardousChemicalCatalog catalogMatch(String chemicalName, String casNo) {
        HazardousChemicalCatalog match = new HazardousChemicalCatalog();
        match.setSerialNo(1);
        match.setChemicalName(chemicalName);
        match.setCasNo(casNo);
        return match;
    }

    private void assertMixtureHighRisk(HazardDecision decision) {
        assertEquals("danger", decision.getStatus());
        assertEquals("涉危风险较高", decision.getRiskLevel());
        assertEquals("该商品涉危风险较高，请按照要求规范申报。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式的危险特性分类鉴别报告。",
                decision.getConclusion());
    }

    private void assertExpandablePolystyreneHit(HazardDecision decision) {
        assertEquals("可发性聚苯乙烯珠体", decision.getTitle());
        assertEquals("danger", decision.getStatus());
        assertEquals("已列入目录", decision.getRiskLevel());
        assertEquals("该商品已被列入《危险化学品目录》，请按照要求规范申报", decision.getConclusion());
    }

    private void assertExpandablePolystyreneComponentHit(HazardDecision decision) {
        assertEquals("danger", decision.getStatus());
        assertEquals("可发性聚苯乙烯珠体", decision.getComponents().get(0).getName());
        assertEquals("已列入目录", decision.getComponents().get(0).getStatusLabel());
        assertEquals("orange", decision.getComponents().get(0).getStatusType());
    }

    private PureSearchRequest pureRequest(String keyword) {
        PureSearchRequest request = new PureSearchRequest();
        request.setKeyword(keyword);
        return request;
    }
}
