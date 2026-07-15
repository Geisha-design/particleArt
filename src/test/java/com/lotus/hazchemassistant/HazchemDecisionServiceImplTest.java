package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureComponentRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.entity.HazardousChemicalCatalog;
import com.lotus.hazchemassistant.modules.hazchem.mapper.HazardousChemicalCatalogMapper;
import com.lotus.hazchemassistant.modules.hazchem.mapper.ImportDangerousChemicalSampleMapper;
import com.lotus.hazchemassistant.modules.hazchem.service.HazchemDecisionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HazchemDecisionServiceImplTest {

    private HazardousChemicalCatalogMapper catalogMapper;
    private HazchemDecisionServiceImpl service;

    @BeforeEach
    void setUp() {
        catalogMapper = mock(HazardousChemicalCatalogMapper.class);
        ImportDangerousChemicalSampleMapper importSampleMapper = mock(ImportDangerousChemicalSampleMapper.class);
        service = new HazchemDecisionServiceImpl(catalogMapper, importSampleMapper);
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
    void mixtureKeepsEnteredNameWhenComponentDoesNotMatch() {
        when(catalogMapper.findExactMatches(any(), any(), anyInt())).thenReturn(List.of());

        HazardDecision decision = service.searchMixture(mixtureRequest("自定义成分"));

        assertEquals("自定义成分", decision.getComponents().get(0).getName());
    }

    private MixtureSearchRequest mixtureRequest(String componentName) {
        MixtureComponentRequest component = new MixtureComponentRequest();
        component.setName(componentName);

        MixtureSearchRequest request = new MixtureSearchRequest();
        request.setProductName("测试商品");
        request.setComponents(List.of(component));
        return request;
    }
}
