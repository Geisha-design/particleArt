package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.util.HazardousChemicalNameHelper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HazardousChemicalNameHelperTest {

    @Test
    void movesStableQualifierBeforeChemicalName() {
        assertEquals(
                "稳定的二聚丙烯醛",
                HazardousChemicalNameHelper.toDisplayName("二聚丙烯醛[稳定的]")
        );
    }

    @Test
    void movesDryQualifierBeforeChemicalName() {
        assertEquals(
                "干燥的金属锆粉",
                HazardousChemicalNameHelper.toDisplayName("金属锆粉[干燥的]")
        );
    }

    @Test
    void addsConnectorForConditionQualifier() {
        assertEquals(
                "含水或水加乙醇≥20%的叠氮化铅",
                HazardousChemicalNameHelper.toDisplayName("叠氮化铅[含水或水加乙醇≥20%]")
        );
    }

    @Test
    void leavesUnqualifiedNameUnchanged() {
        assertEquals("乙醇", HazardousChemicalNameHelper.toDisplayName("乙醇"));
    }
}
