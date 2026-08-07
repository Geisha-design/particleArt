package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.searchstats.dto.PopularCombinationItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularSearchItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchTrendPoint;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchReportWorkbookBuilder;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchReportWorkbookBuilderTest {

    @Test
    void buildsReadableWorkbookWithoutLosingLongIds() throws Exception {
        SearchReportWorkbookBuilder builder = new SearchReportWorkbookBuilder();
        SearchRecordVO record = record();
        byte[] bytes = builder.build(filter(), overview(), List.of(record));
        assertTrue(bytes.length > 1_000);

        Path samplePath = Path.of("target/search-statistics-sample.xlsx");
        Files.createDirectories(samplePath.getParent());
        Files.write(samplePath, bytes);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(3, workbook.getNumberOfSheets());
            assertNotNull(workbook.getSheet("统计概览"));
            assertNotNull(workbook.getSheet("搜索明细"));
            assertNotNull(workbook.getSheet("组合成分明细"));
            assertEquals("危化品申报助手搜索数据统计报表",
                    workbook.getSheet("统计概览").getRow(0).getCell(0).getStringCellValue());
            assertEquals(CellType.STRING, workbook.getSheet("搜索明细").getRow(1).getCell(0).getCellType());
            assertEquals("1999999999999999999",
                    workbook.getSheet("搜索明细").getRow(1).getCell(0).getStringCellValue());
            assertEquals("yyyy-mm-dd hh:mm:ss",
                    workbook.getSheet("搜索明细").getRow(1).getCell(1).getCellStyle().getDataFormatString());
            assertEquals(1, workbook.getSheet("组合成分明细").getLastRowNum());

            var overviewSheet = workbook.getSheet("统计概览");
            assertFalse(overviewSheet.isDisplayGridlines());
            assertTrue(overviewSheet.getMergedRegions().contains(CellRangeAddress.valueOf("A5:C5")));
            assertTrue(overviewSheet.getPrintSetup().getLandscape());
            assertEquals(1, overviewSheet.getPrintSetup().getFitWidth());
            assertEquals("FF1F4E78", ((XSSFCellStyle) overviewSheet.getRow(0).getCell(0).getCellStyle())
                    .getFillForegroundXSSFColor().getARGBHex());

            var recordSheet = workbook.getSheet("搜索明细");
            assertEquals("FFFDE8E7", ((XSSFCellStyle) recordSheet.getRow(1).getCell(8).getCellStyle())
                    .getFillForegroundXSSFColor().getARGBHex());
            var componentSheet = workbook.getSheet("组合成分明细");
            assertEquals("FFDCFCE7", ((XSSFCellStyle) componentSheet.getRow(1).getCell(5).getCellStyle())
                    .getFillForegroundXSSFColor().getARGBHex());
        }
    }

    @Test
    void reportGenerationDoesNotReferencePoiOrAwt() throws Exception {
        assertNoRuntimeReference(SearchReportWorkbookBuilder.class, "org/apache/poi/");
        assertNoRuntimeReference(SearchReportWorkbookBuilder.class, "java/awt/");
    }

    private void assertNoRuntimeReference(Class<?> type, String forbiddenPackage) throws Exception {
        String classResource = "/" + type.getName().replace('.', '/') + ".class";
        try (var stream = type.getResourceAsStream(classResource)) {
            assertNotNull(stream, "无法读取类文件：" + type.getName());
            String bytecode = new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
            assertFalse(bytecode.contains(forbiddenPackage),
                    () -> type.getName() + " 不应依赖 " + forbiddenPackage);
        }
        for (Class<?> nestedClass : type.getDeclaredClasses()) {
            assertNoRuntimeReference(nestedClass, forbiddenPackage);
        }
    }

    private SearchStatisticsFilterRequest filter() {
        SearchStatisticsFilterRequest filter = new SearchStatisticsFilterRequest();
        filter.setStartDate(LocalDate.of(2026, 7, 1));
        filter.setEndDate(LocalDate.of(2026, 7, 31));
        return filter;
    }

    private SearchStatisticsOverview overview() {
        SearchStatisticsCountVO counts = new SearchStatisticsCountVO();
        counts.setTotalSearches(8);
        counts.setPureSearches(5);
        counts.setMixtureSearches(3);
        counts.setDangerSearches(6);
        counts.setUnknownSearches(2);
        counts.setUniqueSearches(6);
        counts.setUniqueCombinations(2);

        SearchTrendPoint trend = new SearchTrendPoint();
        trend.setDate(LocalDate.of(2026, 7, 27));
        trend.setTotalCount(8);
        trend.setPureCount(5);
        trend.setMixtureCount(3);

        PopularSearchItem popular = new PopularSearchItem();
        popular.setQueryType("pure");
        popular.setQueryText("苯");
        popular.setSearchCount(4);
        popular.setLastSearchTime(LocalDateTime.of(2026, 7, 27, 9, 0));

        PopularCombinationItem combination = new PopularCombinationItem();
        combination.setProductName("清洗剂");
        combination.setCombinationSummary("乙醇70% + 水30%");
        combination.setComponentCount(2);
        combination.setSearchCount(3);
        combination.setLastSearchTime(LocalDateTime.of(2026, 7, 27, 9, 10));

        SearchStatisticsOverview overview = new SearchStatisticsOverview();
        overview.setCounts(counts);
        overview.setTrend(List.of(trend));
        overview.setTopSearches(List.of(popular));
        overview.setTopCombinations(List.of(combination));
        return overview;
    }

    private SearchRecordVO record() {
        SearchComponentVO component = new SearchComponentVO();
        component.setSortNo(1);
        component.setComponentName("乙醇");
        component.setCasNo("64-17-5");
        component.setContentPercent(new BigDecimal("70"));
        component.setMatched(true);
        component.setStatusLabel("已列入目录");

        SearchRecordVO record = new SearchRecordVO();
        record.setId(1_999_999_999_999_999_999L);
        record.setResultId("mixture-test");
        record.setQueryType("mixture");
        record.setQueryText("清洗剂");
        record.setProductName("清洗剂");
        record.setCombinationSummary("乙醇70% + 水30%");
        record.setComponentCount(2);
        record.setResultTitle("清洗剂");
        record.setResultStatus("danger");
        record.setRiskLevel("高风险");
        record.setMatchedSummary("主要成分命中目录");
        record.setSource("MINIPROGRAM");
        record.setCreateTime(LocalDateTime.of(2026, 7, 27, 9, 0));
        record.setComponents(List.of(component));
        return record;
    }
}
