package com.lotus.hazchemassistant.modules.searchstats.service;

import com.lotus.hazchemassistant.modules.searchstats.dto.PopularCombinationItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularSearchItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchTrendPoint;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class SearchReportWorkbookBuilder {

    private static final String[] RECORD_HEADERS = {
            "记录ID", "查询时间", "查询类型", "搜索内容", "商品名称", "组合内容",
            "成分数量", "判定结果标题", "结果状态", "风险等级", "命中依据", "来源"
    };
    private static final String[] COMPONENT_HEADERS = {
            "搜索记录ID", "输入顺序", "成分名称", "CAS号", "含量(%)", "是否命中目录", "成分状态"
    };

    public byte[] build(SearchStatisticsFilterRequest filter, SearchStatisticsOverview overview,
                        List<SearchRecordVO> records) {
        SXSSFWorkbook workbook = new SXSSFWorkbook(200);
        workbook.setCompressTempFiles(true);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Styles styles = createStyles(workbook);
            buildOverviewSheet(workbook, styles, filter, overview);
            buildRecordSheet(workbook, styles, records);
            buildComponentSheet(workbook, styles, records);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("搜索统计报表生成失败", e);
        } finally {
            workbook.dispose();
            try {
                workbook.close();
            } catch (IOException ignored) {
                // 报表主体已写出，关闭临时资源失败不覆盖原始结果或异常。
            }
        }
    }

    private void buildOverviewSheet(Workbook workbook, Styles styles, SearchStatisticsFilterRequest filter,
                                    SearchStatisticsOverview overview) {
        Sheet sheet = workbook.createSheet("统计概览");
        sheet.setDisplayGridlines(false);
        sheet.setColumnWidth(0, 22 * 256);
        sheet.setColumnWidth(1, 18 * 256);
        sheet.setColumnWidth(2, 18 * 256);
        sheet.setColumnWidth(3, 18 * 256);
        sheet.setColumnWidth(4, 4 * 256);
        sheet.setColumnWidth(5, 22 * 256);
        sheet.setColumnWidth(6, 42 * 256);
        sheet.setColumnWidth(7, 16 * 256);
        sheet.setColumnWidth(8, 22 * 256);

        sheet.createFreezePane(0, 4);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 8));
        Cell title = sheet.createRow(0).createCell(0);
        title.setCellValue("危化品申报助手搜索数据统计报表");
        title.setCellStyle(styles.title());
        sheet.getRow(0).setHeightInPoints(30);

        Row generated = sheet.createRow(1);
        setLabel(generated, 0, "生成时间", styles.section());
        setValue(generated, 1, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), styles.text());
        setLabel(generated, 3, "筛选范围", styles.section());
        setValue(generated, 4, describeFilter(filter), styles.text());
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(1, 1, 4, 8));

        SearchStatisticsCountVO counts = overview.getCounts();
        Row countHeader = sheet.createRow(3);
        String[] countLabels = {"搜索总次数", "纯净物查询", "混合物查询", "唯一搜索数", "唯一组合数",
                "危险结果", "警告结果", "安全结果", "未知结果"};
        long[] countValues = {counts.getTotalSearches(), counts.getPureSearches(), counts.getMixtureSearches(),
                counts.getUniqueSearches(), counts.getUniqueCombinations(), counts.getDangerSearches(),
                counts.getWarningSearches(), counts.getSafeSearches(), counts.getUnknownSearches()};
        for (int column = 0; column < countLabels.length; column++) {
            setLabel(countHeader, column, countLabels[column], styles.header());
            Row valueRow = sheet.getRow(4) == null ? sheet.createRow(4) : sheet.getRow(4);
            setNumber(valueRow, column, countValues[column], styles.kpi());
        }

        int trendStart = 7;
        setSectionTitle(sheet, trendStart, 0, 3, "每日搜索趋势", styles.sectionTitle());
        Row trendHeader = sheet.createRow(trendStart + 1);
        writeHeaders(trendHeader, new String[]{"日期", "总次数", "纯净物", "混合物"}, styles.header());
        int rowIndex = trendStart + 2;
        for (SearchTrendPoint point : overview.getTrend()) {
            Row row = sheet.createRow(rowIndex++);
            setDate(row, 0, point.getDate(), styles.date());
            setNumber(row, 1, point.getTotalCount(), styles.number());
            setNumber(row, 2, point.getPureCount(), styles.number());
            setNumber(row, 3, point.getMixtureCount(), styles.number());
        }

        int topStart = 7;
        setSectionTitle(sheet, topStart, 5, 8, "热门搜索", styles.sectionTitle());
        Row topHeader = sheet.getRow(topStart + 1);
        if (topHeader == null) topHeader = sheet.createRow(topStart + 1);
        writeHeadersAt(topHeader, 5, new String[]{"查询类型", "搜索内容", "次数", "最近搜索时间"}, styles.header());
        int topRow = topStart + 2;
        for (PopularSearchItem item : overview.getTopSearches()) {
            Row row = sheet.getRow(topRow) == null ? sheet.createRow(topRow) : sheet.getRow(topRow);
            setValue(row, 5, typeText(item.getQueryType()), styles.text());
            setValue(row, 6, item.getQueryText(), styles.wrap());
            setNumber(row, 7, item.getSearchCount(), styles.number());
            setDateTime(row, 8, item.getLastSearchTime(), styles.dateTime());
            topRow++;
        }

        int combinationStart = Math.max(rowIndex, topRow) + 2;
        setSectionTitle(sheet, combinationStart, 0, 4, "热门混合物组合", styles.sectionTitle());
        Row combinationHeader = sheet.createRow(combinationStart + 1);
        writeHeaders(combinationHeader, new String[]{"商品名称", "组合内容", "成分数量", "次数", "最近搜索时间"}, styles.header());
        int combinationRow = combinationStart + 2;
        for (PopularCombinationItem item : overview.getTopCombinations()) {
            Row row = sheet.createRow(combinationRow++);
            setValue(row, 0, item.getProductName(), styles.text());
            setValue(row, 1, item.getCombinationSummary(), styles.wrap());
            setNumber(row, 2, item.getComponentCount(), styles.number());
            setNumber(row, 3, item.getSearchCount(), styles.number());
            setDateTime(row, 4, item.getLastSearchTime(), styles.dateTime());
        }
    }

    private void buildRecordSheet(Workbook workbook, Styles styles, List<SearchRecordVO> records) {
        Sheet sheet = workbook.createSheet("搜索明细");
        sheet.setDisplayGridlines(false);
        sheet.createFreezePane(0, 1);
        Row header = sheet.createRow(0);
        writeHeaders(header, RECORD_HEADERS, styles.header());
        int rowIndex = 1;
        for (SearchRecordVO record : records) {
            Row row = sheet.createRow(rowIndex++);
            setId(row, 0, record.getId(), styles.id());
            setDateTime(row, 1, record.getCreateTime(), styles.dateTime());
            setValue(row, 2, typeText(record.getQueryType()), styles.text());
            setValue(row, 3, record.getQueryText(), styles.wrap());
            setValue(row, 4, record.getProductName(), styles.wrap());
            setValue(row, 5, record.getCombinationSummary(), styles.wrap());
            setNumber(row, 6, record.getComponentCount(), styles.number());
            setValue(row, 7, record.getResultTitle(), styles.wrap());
            setValue(row, 8, statusText(record.getResultStatus()), styles.text());
            setValue(row, 9, record.getRiskLevel(), styles.text());
            setValue(row, 10, record.getMatchedSummary(), styles.wrap());
            setValue(row, 11, sourceText(record.getSource()), styles.text());
        }
        if (!records.isEmpty()) {
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, records.size(), 0, RECORD_HEADERS.length - 1));
        }
        int[] widths = {22, 20, 12, 28, 28, 52, 12, 32, 12, 16, 56, 14};
        setColumnWidths(sheet, widths);
    }

    private void buildComponentSheet(Workbook workbook, Styles styles, List<SearchRecordVO> records) {
        Sheet sheet = workbook.createSheet("组合成分明细");
        sheet.setDisplayGridlines(false);
        sheet.createFreezePane(0, 1);
        Row header = sheet.createRow(0);
        writeHeaders(header, COMPONENT_HEADERS, styles.header());
        int rowIndex = 1;
        for (SearchRecordVO record : records) {
            if (record.getComponents() == null) continue;
            for (SearchComponentVO component : record.getComponents()) {
                Row row = sheet.createRow(rowIndex++);
                setId(row, 0, record.getId(), styles.id());
                setNumber(row, 1, component.getSortNo(), styles.number());
                setValue(row, 2, component.getComponentName(), styles.text());
                setValue(row, 3, component.getCasNo(), styles.text());
                setDecimal(row, 4, component.getContentPercent(), styles.decimal());
                setValue(row, 5, Boolean.TRUE.equals(component.getMatched()) ? "是" : "否", styles.text());
                setValue(row, 6, component.getStatusLabel(), styles.text());
            }
        }
        if (rowIndex > 1) {
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, rowIndex - 1, 0, COMPONENT_HEADERS.length - 1));
        }
        setColumnWidths(sheet, new int[]{22, 12, 30, 22, 14, 16, 18});
    }

    private Styles createStyles(Workbook workbook) {
        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 18);
        titleFont.setColor(IndexedColors.WHITE.getIndex());
        CellStyle title = workbook.createCellStyle();
        title.setFont(titleFont);
        title.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        title.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        title.setAlignment(HorizontalAlignment.CENTER);
        title.setVerticalAlignment(VerticalAlignment.CENTER);

        Font boldFont = workbook.createFont();
        boldFont.setBold(true);
        CellStyle header = workbook.createCellStyle();
        header.setFont(boldFont);
        header.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setAlignment(HorizontalAlignment.CENTER);
        header.setVerticalAlignment(VerticalAlignment.CENTER);
        header.setBorderBottom(BorderStyle.THIN);

        CellStyle sectionTitle = workbook.createCellStyle();
        sectionTitle.cloneStyleFrom(header);
        sectionTitle.setAlignment(HorizontalAlignment.LEFT);

        CellStyle section = workbook.createCellStyle();
        section.setFont(boldFont);
        section.setAlignment(HorizontalAlignment.LEFT);

        CellStyle text = workbook.createCellStyle();
        text.setVerticalAlignment(VerticalAlignment.TOP);
        CellStyle wrap = workbook.createCellStyle();
        wrap.cloneStyleFrom(text);
        wrap.setWrapText(true);

        CellStyle number = workbook.createCellStyle();
        number.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
        number.setAlignment(HorizontalAlignment.RIGHT);
        CellStyle id = workbook.createCellStyle();
        id.setDataFormat(workbook.createDataFormat().getFormat("@"));
        CellStyle decimal = workbook.createCellStyle();
        decimal.setDataFormat(workbook.createDataFormat().getFormat("0.###"));
        CellStyle date = workbook.createCellStyle();
        date.setDataFormat(workbook.createDataFormat().getFormat("yyyy-mm-dd"));
        CellStyle dateTime = workbook.createCellStyle();
        dateTime.setDataFormat(workbook.createDataFormat().getFormat("yyyy-mm-dd hh:mm:ss"));
        CellStyle kpi = workbook.createCellStyle();
        kpi.cloneStyleFrom(number);
        Font kpiFont = workbook.createFont();
        kpiFont.setBold(true);
        kpiFont.setFontHeightInPoints((short) 16);
        kpiFont.setColor(IndexedColors.DARK_BLUE.getIndex());
        kpi.setFont(kpiFont);
        kpi.setAlignment(HorizontalAlignment.CENTER);

        return new Styles(title, header, sectionTitle, section, text, wrap, number, id, decimal, date, dateTime, kpi);
    }

    private String describeFilter(SearchStatisticsFilterRequest filter) {
        String dates = (filter.getStartDate() == null ? "不限" : filter.getStartDate()) + " 至 "
                + (filter.getEndDate() == null ? "不限" : filter.getEndDate());
        return dates + "；类型：" + (hasText(filter.getQueryType()) ? typeText(filter.getQueryType()) : "全部")
                + "；状态：" + (hasText(filter.getResultStatus()) ? statusText(filter.getResultStatus()) : "全部")
                + "；关键词：" + (hasText(filter.getKeyword()) ? filter.getKeyword().strip() : "无");
    }

    private void setSectionTitle(Sheet sheet, int rowIndex, int startColumn, int endColumn, String value, CellStyle style) {
        Row row = sheet.getRow(rowIndex) == null ? sheet.createRow(rowIndex) : sheet.getRow(rowIndex);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowIndex, rowIndex, startColumn, endColumn));
        setValue(row, startColumn, value, style);
    }

    private void writeHeaders(Row row, String[] headers, CellStyle style) {
        writeHeadersAt(row, 0, headers, style);
    }

    private void writeHeadersAt(Row row, int startColumn, String[] headers, CellStyle style) {
        for (int index = 0; index < headers.length; index++) {
            setValue(row, startColumn + index, headers[index], style);
        }
    }

    private void setLabel(Row row, int column, String value, CellStyle style) {
        setValue(row, column, value, style);
    }

    private void setValue(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void setNumber(Row row, int column, Number value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value != null) cell.setCellValue(value.doubleValue());
        cell.setCellStyle(style);
    }

    private void setId(Row row, int column, Long value, CellStyle style) {
        setValue(row, column, value == null ? null : value.toString(), style);
    }

    private void setDecimal(Row row, int column, BigDecimal value, CellStyle style) {
        setNumber(row, column, value, style);
    }

    private void setDate(Row row, int column, LocalDate value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value != null) cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void setDateTime(Row row, int column, LocalDateTime value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value != null) cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void setColumnWidths(Sheet sheet, int[] widths) {
        for (int column = 0; column < widths.length; column++) {
            sheet.setColumnWidth(column, widths[column] * 256);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String typeText(String value) {
        return "mixture".equals(value) ? "混合物" : "pure".equals(value) ? "纯净物" : value;
    }

    private String statusText(String value) {
        if (value == null) return "";
        return switch (value) {
            case "danger" -> "危险";
            case "warning" -> "警告";
            case "safe" -> "安全";
            case "unknown" -> "未知";
            default -> value;
        };
    }

    private String sourceText(String value) {
        return "MINIPROGRAM".equals(value) ? "微信小程序" : value;
    }

    private record Styles(CellStyle title, CellStyle header, CellStyle sectionTitle, CellStyle section,
                          CellStyle text, CellStyle wrap, CellStyle number, CellStyle id, CellStyle decimal,
                          CellStyle date, CellStyle dateTime, CellStyle kpi) {
    }
}
