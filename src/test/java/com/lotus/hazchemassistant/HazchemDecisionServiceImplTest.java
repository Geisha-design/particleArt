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
        when(catalogMapper.findExactMatches(any(), nullable(String.class), anyInt()))
                .thenReturn(List.of(match));

        HazardDecision decision = service.searchPure(pureRequest("苯"));

        assertEquals("danger", decision.getStatus());
        assertEquals("已列入目录", decision.getRiskLevel());
        assertEquals("该商品已被列入《危险化学品目录》，请按照要求规范申报", decision.getConclusion());
        verify(importSampleMapper, never()).countByProductName(any());
    }

    @Test
    void pureCatalogMissUsesExactProductNameImportDeclarationMatch() {
        when(catalogMapper.findExactMatches(any(), nullable(String.class), anyInt()))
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
        when(catalogMapper.findExactMatches(any(), nullable(String.class), anyInt()))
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
        assertEquals("blue", decision.getComponents().get(0).getStatusType());
    }

    private PureSearchRequest pureRequest(String keyword) {
        PureSearchRequest request = new PureSearchRequest();
        request.setKeyword(keyword);
        return request;
    }
}
