package com.lotus.hazchemassistant.modules.searchstats.service;

import com.lotus.hazchemassistant.modules.searchstats.dto.PopularCombinationItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularSearchItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchTrendPoint;
import org.springframework.stereotype.Component;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class SearchReportWorkbookBuilder {

    private static final String SPREADSHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String RELATIONSHIP_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String PACKAGE_RELATIONSHIP_NS = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String CONTENT_TYPES_NS = "http://schemas.openxmlformats.org/package/2006/content-types";

    private static final int STYLE_TITLE = 1;
    private static final int STYLE_HEADER = 2;
    private static final int STYLE_SECTION_TITLE = 3;
    private static final int STYLE_SECTION = 4;
    private static final int STYLE_TEXT = 5;
    private static final int STYLE_WRAP = 6;
    private static final int STYLE_NUMBER = 7;
    private static final int STYLE_ID = 8;
    private static final int STYLE_DECIMAL = 9;
    private static final int STYLE_DATE = 10;
    private static final int STYLE_DATE_TIME = 11;
    private static final int STYLE_KPI = 12;
    private static final int MAX_CELL_TEXT_LENGTH = 32_767;

    private static final int[] OVERVIEW_WIDTHS = {22, 18, 18, 18, 4, 22, 42, 16, 22};
    private static final int[] RECORD_WIDTHS = {22, 20, 12, 28, 28, 52, 12, 32, 12, 16, 56, 14};
    private static final int[] COMPONENT_WIDTHS = {22, 12, 30, 22, 14, 16, 18};

    private static final String[] RECORD_HEADERS = {
            "记录ID", "查询时间", "查询类型", "搜索内容", "商品名称", "组合内容",
            "成分数量", "判定结果标题", "结果状态", "风险等级", "命中依据", "来源"
    };
    private static final String[] COMPONENT_HEADERS = {
            "搜索记录ID", "输入顺序", "成分名称", "CAS号", "含量(%)", "是否命中目录", "成分状态"
    };

    private final XMLOutputFactory xmlOutputFactory = XMLOutputFactory.newFactory();

    public byte[] build(SearchStatisticsFilterRequest filter, SearchStatisticsOverview overview,
                        List<SearchRecordVO> records) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            writeContentTypes(zip);
            writeRootRelationships(zip);
            writeWorkbook(zip);
            writeWorkbookRelationships(zip);
            writeStyles(zip);
            writeOverviewSheet(zip, filter, overview);
            writeRecordSheet(zip, records);
            writeComponentSheet(zip, records);
            zip.finish();
            return output.toByteArray();
        } catch (IOException | XMLStreamException e) {
            throw new IllegalStateException("搜索统计报表生成失败", e);
        }
    }

    private void writeContentTypes(ZipOutputStream zip) throws IOException, XMLStreamException {
        writeXmlEntry(zip, "[Content_Types].xml", xml -> {
            xml.writeStartElement("Types");
            xml.writeDefaultNamespace(CONTENT_TYPES_NS);
            writeType(xml, "Default", "Extension", "rels", "ContentType",
                    "application/vnd.openxmlformats-package.relationships+xml");
            writeType(xml, "Default", "Extension", "xml", "ContentType", "application/xml");
            writeType(xml, "Override", "PartName", "/xl/workbook.xml", "ContentType",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml");
            writeType(xml, "Override", "PartName", "/xl/styles.xml", "ContentType",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml");
            for (int sheet = 1; sheet <= 3; sheet++) {
                writeType(xml, "Override", "PartName", "/xl/worksheets/sheet" + sheet + ".xml",
                        "ContentType", "application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml");
            }
            xml.writeEndElement();
        });
    }

    private void writeRootRelationships(ZipOutputStream zip) throws IOException, XMLStreamException {
        writeXmlEntry(zip, "_rels/.rels", xml -> {
            xml.writeStartElement("Relationships");
            xml.writeDefaultNamespace(PACKAGE_RELATIONSHIP_NS);
            writeRelationship(xml, "rId1",
                    "http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument",
                    "xl/workbook.xml");
            xml.writeEndElement();
        });
    }

    private void writeWorkbook(ZipOutputStream zip) throws IOException, XMLStreamException {
        writeXmlEntry(zip, "xl/workbook.xml", xml -> {
            xml.writeStartElement("workbook");
            xml.writeDefaultNamespace(SPREADSHEET_NS);
            xml.writeNamespace("r", RELATIONSHIP_NS);
            xml.writeStartElement("bookViews");
            xml.writeEmptyElement("workbookView");
            xml.writeAttribute("activeTab", "0");
            xml.writeEndElement();
            xml.writeStartElement("sheets");
            writeWorkbookSheet(xml, "统计概览", 1, "rId1");
            writeWorkbookSheet(xml, "搜索明细", 2, "rId2");
            writeWorkbookSheet(xml, "组合成分明细", 3, "rId3");
            xml.writeEndElement();
            xml.writeEmptyElement("calcPr");
            xml.writeAttribute("calcId", "191029");
            xml.writeEndElement();
        });
    }

    private void writeWorkbookRelationships(ZipOutputStream zip) throws IOException, XMLStreamException {
        writeXmlEntry(zip, "xl/_rels/workbook.xml.rels", xml -> {
            xml.writeStartElement("Relationships");
            xml.writeDefaultNamespace(PACKAGE_RELATIONSHIP_NS);
            for (int sheet = 1; sheet <= 3; sheet++) {
                writeRelationship(xml, "rId" + sheet,
                        "http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet",
                        "worksheets/sheet" + sheet + ".xml");
            }
            writeRelationship(xml, "rId4",
                    "http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles",
                    "styles.xml");
            xml.writeEndElement();
        });
    }

    private void writeStyles(ZipOutputStream zip) throws IOException, XMLStreamException {
        writeXmlEntry(zip, "xl/styles.xml", xml -> {
            xml.writeStartElement("styleSheet");
            xml.writeDefaultNamespace(SPREADSHEET_NS);

            xml.writeStartElement("numFmts");
            xml.writeAttribute("count", "5");
            writeNumberFormat(xml, 164, "#,##0");
            writeNumberFormat(xml, 165, "@");
            writeNumberFormat(xml, 166, "0.###");
            writeNumberFormat(xml, 167, "yyyy-mm-dd");
            writeNumberFormat(xml, 168, "yyyy-mm-dd hh:mm:ss");
            xml.writeEndElement();

            xml.writeStartElement("fonts");
            xml.writeAttribute("count", "4");
            writeFont(xml, false, 11, null);
            writeFont(xml, true, 18, "FFFFFFFF");
            writeFont(xml, true, 11, null);
            writeFont(xml, true, 16, "FF1F4E78");
            xml.writeEndElement();

            xml.writeStartElement("fills");
            xml.writeAttribute("count", "4");
            writeFill(xml, "none", null);
            writeFill(xml, "gray125", null);
            writeFill(xml, "solid", "FF1F4E78");
            writeFill(xml, "solid", "FFBDD7EE");
            xml.writeEndElement();

            xml.writeStartElement("borders");
            xml.writeAttribute("count", "2");
            writeBorder(xml, false);
            writeBorder(xml, true);
            xml.writeEndElement();

            xml.writeStartElement("cellStyleXfs");
            xml.writeAttribute("count", "1");
            writeXf(xml, 0, 0, 0, 0, null, null, false);
            xml.writeEndElement();

            xml.writeStartElement("cellXfs");
            xml.writeAttribute("count", "13");
            writeXf(xml, 0, 0, 0, 0, null, null, false);
            writeXf(xml, 0, 1, 2, 0, "center", "center", false);
            writeXf(xml, 0, 2, 3, 1, "center", "center", false);
            writeXf(xml, 0, 2, 3, 1, "left", "center", false);
            writeXf(xml, 0, 2, 0, 0, "left", null, false);
            writeXf(xml, 0, 0, 0, 0, null, "top", false);
            writeXf(xml, 0, 0, 0, 0, null, "top", true);
            writeXf(xml, 164, 0, 0, 0, "right", null, false);
            writeXf(xml, 165, 0, 0, 0, null, null, false);
            writeXf(xml, 166, 0, 0, 0, null, null, false);
            writeXf(xml, 167, 0, 0, 0, null, null, false);
            writeXf(xml, 168, 0, 0, 0, null, null, false);
            writeXf(xml, 164, 3, 0, 0, "center", null, false);
            xml.writeEndElement();

            xml.writeStartElement("cellStyles");
            xml.writeAttribute("count", "1");
            xml.writeEmptyElement("cellStyle");
            xml.writeAttribute("name", "Normal");
            xml.writeAttribute("xfId", "0");
            xml.writeAttribute("builtinId", "0");
            xml.writeEndElement();
            xml.writeEndElement();
        });
    }

    private void writeOverviewSheet(ZipOutputStream zip, SearchStatisticsFilterRequest filter,
                                    SearchStatisticsOverview overview) throws IOException, XMLStreamException {
        Map<Integer, List<ReportCell>> rows = new TreeMap<>();
        addCell(rows, 0, textCell(0, STYLE_TITLE, "危化品申报助手搜索数据统计报表"));
        addCell(rows, 1, textCell(0, STYLE_SECTION, "生成时间"));
        addCell(rows, 1, textCell(1, STYLE_TEXT,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
        addCell(rows, 1, textCell(3, STYLE_SECTION, "筛选范围"));
        addCell(rows, 1, textCell(4, STYLE_TEXT, describeFilter(filter)));

        SearchStatisticsCountVO counts = overview.getCounts();
        String[] countLabels = {"搜索总次数", "纯净物查询", "混合物查询", "唯一搜索数", "唯一组合数",
                "危险结果", "警告结果", "安全结果", "未知结果"};
        long[] countValues = {counts.getTotalSearches(), counts.getPureSearches(), counts.getMixtureSearches(),
                counts.getUniqueSearches(), counts.getUniqueCombinations(), counts.getDangerSearches(),
                counts.getWarningSearches(), counts.getSafeSearches(), counts.getUnknownSearches()};
        for (int column = 0; column < countLabels.length; column++) {
            addCell(rows, 3, textCell(column, STYLE_HEADER, countLabels[column]));
            addCell(rows, 4, numberCell(column, STYLE_KPI, countValues[column]));
        }

        int trendStart = 7;
        addCell(rows, trendStart, textCell(0, STYLE_SECTION_TITLE, "每日搜索趋势"));
        writeHeaders(rows, trendStart + 1, 0, new String[]{"日期", "总次数", "纯净物", "混合物"});
        int trendRow = trendStart + 2;
        for (SearchTrendPoint point : overview.getTrend()) {
            addCell(rows, trendRow, dateCell(0, STYLE_DATE, point.getDate()));
            addCell(rows, trendRow, numberCell(1, STYLE_NUMBER, point.getTotalCount()));
            addCell(rows, trendRow, numberCell(2, STYLE_NUMBER, point.getPureCount()));
            addCell(rows, trendRow, numberCell(3, STYLE_NUMBER, point.getMixtureCount()));
            trendRow++;
        }

        int topStart = 7;
        addCell(rows, topStart, textCell(5, STYLE_SECTION_TITLE, "热门搜索"));
        writeHeaders(rows, topStart + 1, 5, new String[]{"查询类型", "搜索内容", "次数", "最近搜索时间"});
        int topRow = topStart + 2;
        for (PopularSearchItem item : overview.getTopSearches()) {
            addCell(rows, topRow, textCell(5, STYLE_TEXT, typeText(item.getQueryType())));
            addCell(rows, topRow, textCell(6, STYLE_WRAP, item.getQueryText()));
            addCell(rows, topRow, numberCell(7, STYLE_NUMBER, item.getSearchCount()));
            addCell(rows, topRow, dateTimeCell(8, STYLE_DATE_TIME, item.getLastSearchTime()));
            topRow++;
        }

        int combinationStart = Math.max(trendRow, topRow) + 2;
        addCell(rows, combinationStart, textCell(0, STYLE_SECTION_TITLE, "热门混合物组合"));
        writeHeaders(rows, combinationStart + 1, 0,
                new String[]{"商品名称", "组合内容", "成分数量", "次数", "最近搜索时间"});
        int combinationRow = combinationStart + 2;
        for (PopularCombinationItem item : overview.getTopCombinations()) {
            addCell(rows, combinationRow, textCell(0, STYLE_TEXT, item.getProductName()));
            addCell(rows, combinationRow, textCell(1, STYLE_WRAP, item.getCombinationSummary()));
            addCell(rows, combinationRow, numberCell(2, STYLE_NUMBER, item.getComponentCount()));
            addCell(rows, combinationRow, numberCell(3, STYLE_NUMBER, item.getSearchCount()));
            addCell(rows, combinationRow, dateTimeCell(4, STYLE_DATE_TIME, item.getLastSearchTime()));
            combinationRow++;
        }

        List<String> merges = List.of("A1:I1", "E2:I2", "A8:D8", "F8:I8",
                "A" + (combinationStart + 1) + ":E" + (combinationStart + 1));
        writeXmlEntry(zip, "xl/worksheets/sheet1.xml", xml -> {
            startWorksheet(xml, OVERVIEW_WIDTHS, 4);
            for (Map.Entry<Integer, List<ReportCell>> entry : rows.entrySet()) {
                writeRow(xml, entry.getKey(), entry.getValue(), entry.getKey() == 0 ? 30 : null);
            }
            finishWorksheet(xml, null, merges);
        });
    }

    private void writeRecordSheet(ZipOutputStream zip, List<SearchRecordVO> records)
            throws IOException, XMLStreamException {
        writeXmlEntry(zip, "xl/worksheets/sheet2.xml", xml -> {
            startWorksheet(xml, RECORD_WIDTHS, 1);
            writeRow(xml, 0, headerCells(RECORD_HEADERS), null);
            int rowIndex = 1;
            for (SearchRecordVO record : records) {
                List<ReportCell> cells = new ArrayList<>(RECORD_HEADERS.length);
                cells.add(textCell(0, STYLE_ID, record.getId() == null ? null : record.getId().toString()));
                cells.add(dateTimeCell(1, STYLE_DATE_TIME, record.getCreateTime()));
                cells.add(textCell(2, STYLE_TEXT, typeText(record.getQueryType())));
                cells.add(textCell(3, STYLE_WRAP, record.getQueryText()));
                cells.add(textCell(4, STYLE_WRAP, record.getProductName()));
                cells.add(textCell(5, STYLE_WRAP, record.getCombinationSummary()));
                cells.add(numberCell(6, STYLE_NUMBER, record.getComponentCount()));
                cells.add(textCell(7, STYLE_WRAP, record.getResultTitle()));
                cells.add(textCell(8, STYLE_TEXT, statusText(record.getResultStatus())));
                cells.add(textCell(9, STYLE_TEXT, record.getRiskLevel()));
                cells.add(textCell(10, STYLE_WRAP, record.getMatchedSummary()));
                cells.add(textCell(11, STYLE_TEXT, sourceText(record.getSource())));
                writeRow(xml, rowIndex++, cells, null);
            }
            String autoFilter = records.isEmpty() ? null
                    : "A1:" + columnName(RECORD_HEADERS.length - 1) + (records.size() + 1);
            finishWorksheet(xml, autoFilter, List.of());
        });
    }

    private void writeComponentSheet(ZipOutputStream zip, List<SearchRecordVO> records)
            throws IOException, XMLStreamException {
        writeXmlEntry(zip, "xl/worksheets/sheet3.xml", xml -> {
            startWorksheet(xml, COMPONENT_WIDTHS, 1);
            writeRow(xml, 0, headerCells(COMPONENT_HEADERS), null);
            int rowIndex = 1;
            for (SearchRecordVO record : records) {
                if (record.getComponents() == null) {
                    continue;
                }
                for (SearchComponentVO component : record.getComponents()) {
                    List<ReportCell> cells = new ArrayList<>(COMPONENT_HEADERS.length);
                    cells.add(textCell(0, STYLE_ID, record.getId() == null ? null : record.getId().toString()));
                    cells.add(numberCell(1, STYLE_NUMBER, component.getSortNo()));
                    cells.add(textCell(2, STYLE_TEXT, component.getComponentName()));
                    cells.add(textCell(3, STYLE_TEXT, component.getCasNo()));
                    cells.add(numberCell(4, STYLE_DECIMAL, component.getContentPercent()));
                    cells.add(textCell(5, STYLE_TEXT, Boolean.TRUE.equals(component.getMatched()) ? "是" : "否"));
                    cells.add(textCell(6, STYLE_TEXT, component.getStatusLabel()));
                    writeRow(xml, rowIndex++, cells, null);
                }
            }
            String autoFilter = rowIndex == 1 ? null
                    : "A1:" + columnName(COMPONENT_HEADERS.length - 1) + rowIndex;
            finishWorksheet(xml, autoFilter, List.of());
        });
    }

    private void startWorksheet(XMLStreamWriter xml, int[] widths, int frozenRows) throws XMLStreamException {
        xml.writeStartElement("worksheet");
        xml.writeDefaultNamespace(SPREADSHEET_NS);
        xml.writeStartElement("sheetViews");
        xml.writeStartElement("sheetView");
        xml.writeAttribute("showGridLines", "0");
        xml.writeAttribute("workbookViewId", "0");
        if (frozenRows > 0) {
            xml.writeEmptyElement("pane");
            xml.writeAttribute("ySplit", Integer.toString(frozenRows));
            xml.writeAttribute("topLeftCell", "A" + (frozenRows + 1));
            xml.writeAttribute("activePane", "bottomLeft");
            xml.writeAttribute("state", "frozen");
        }
        xml.writeEndElement();
        xml.writeEndElement();
        xml.writeEmptyElement("sheetFormatPr");
        xml.writeAttribute("defaultRowHeight", "15");
        xml.writeStartElement("cols");
        for (int column = 0; column < widths.length; column++) {
            xml.writeEmptyElement("col");
            xml.writeAttribute("min", Integer.toString(column + 1));
            xml.writeAttribute("max", Integer.toString(column + 1));
            xml.writeAttribute("width", Integer.toString(widths[column]));
            xml.writeAttribute("customWidth", "1");
        }
        xml.writeEndElement();
        xml.writeStartElement("sheetData");
    }

    private void finishWorksheet(XMLStreamWriter xml, String autoFilter, List<String> merges)
            throws XMLStreamException {
        xml.writeEndElement();
        if (autoFilter != null) {
            xml.writeEmptyElement("autoFilter");
            xml.writeAttribute("ref", autoFilter);
        }
        if (!merges.isEmpty()) {
            xml.writeStartElement("mergeCells");
            xml.writeAttribute("count", Integer.toString(merges.size()));
            for (String merge : merges) {
                xml.writeEmptyElement("mergeCell");
                xml.writeAttribute("ref", merge);
            }
            xml.writeEndElement();
        }
        xml.writeEndElement();
    }

    private void writeRow(XMLStreamWriter xml, int zeroBasedRow, List<ReportCell> cells, Integer height)
            throws XMLStreamException {
        cells.sort(Comparator.comparingInt(ReportCell::column));
        xml.writeStartElement("row");
        xml.writeAttribute("r", Integer.toString(zeroBasedRow + 1));
        if (height != null) {
            xml.writeAttribute("ht", Integer.toString(height));
            xml.writeAttribute("customHeight", "1");
        }
        for (ReportCell cell : cells) {
            writeCell(xml, zeroBasedRow, cell);
        }
        xml.writeEndElement();
    }

    private void writeCell(XMLStreamWriter xml, int zeroBasedRow, ReportCell cell) throws XMLStreamException {
        xml.writeStartElement("c");
        xml.writeAttribute("r", columnName(cell.column()) + (zeroBasedRow + 1));
        xml.writeAttribute("s", Integer.toString(cell.style()));
        if (cell.kind() == CellKind.TEXT) {
            xml.writeAttribute("t", "inlineStr");
            xml.writeStartElement("is");
            xml.writeStartElement("t");
            xml.writeAttribute("xml", "http://www.w3.org/XML/1998/namespace", "space", "preserve");
            xml.writeCharacters(sanitizeCellText(cell.value()));
            xml.writeEndElement();
            xml.writeEndElement();
        } else if (cell.kind() == CellKind.NUMBER && cell.value() != null) {
            xml.writeStartElement("v");
            xml.writeCharacters(cell.value());
            xml.writeEndElement();
        }
        xml.writeEndElement();
    }

    private List<ReportCell> headerCells(String[] headers) {
        List<ReportCell> cells = new ArrayList<>(headers.length);
        for (int column = 0; column < headers.length; column++) {
            cells.add(textCell(column, STYLE_HEADER, headers[column]));
        }
        return cells;
    }

    private void writeHeaders(Map<Integer, List<ReportCell>> rows, int row, int startColumn, String[] headers) {
        for (int index = 0; index < headers.length; index++) {
            addCell(rows, row, textCell(startColumn + index, STYLE_HEADER, headers[index]));
        }
    }

    private void addCell(Map<Integer, List<ReportCell>> rows, int row, ReportCell cell) {
        rows.computeIfAbsent(row, ignored -> new ArrayList<>()).add(cell);
    }

    private ReportCell textCell(int column, int style, String value) {
        return new ReportCell(column, style, CellKind.TEXT, value == null ? "" : value);
    }

    private ReportCell numberCell(int column, int style, Number value) {
        return new ReportCell(column, style, value == null ? CellKind.BLANK : CellKind.NUMBER,
                value == null ? null : numberText(value));
    }

    private ReportCell dateCell(int column, int style, LocalDate value) {
        return new ReportCell(column, style, value == null ? CellKind.BLANK : CellKind.NUMBER,
                value == null ? null : Double.toString(excelDate(value)));
    }

    private ReportCell dateTimeCell(int column, int style, LocalDateTime value) {
        return new ReportCell(column, style, value == null ? CellKind.BLANK : CellKind.NUMBER,
                value == null ? null : Double.toString(excelDateTime(value)));
    }

    private String numberText(Number value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        return value.toString();
    }

    private double excelDate(LocalDate value) {
        return value.toEpochDay() + 25_569d;
    }

    private double excelDateTime(LocalDateTime value) {
        double seconds = value.toLocalTime().toSecondOfDay() + value.getNano() / 1_000_000_000d;
        return excelDate(value.toLocalDate()) + seconds / 86_400d;
    }

    private String sanitizeCellText(String value) {
        StringBuilder sanitized = new StringBuilder(Math.min(value.length(), MAX_CELL_TEXT_LENGTH));
        value.codePoints().forEach(codePoint -> {
            if (sanitized.length() >= MAX_CELL_TEXT_LENGTH) {
                return;
            }
            if (codePoint == 0x9 || codePoint == 0xA || codePoint == 0xD
                    || codePoint >= 0x20 && codePoint <= 0xD7FF
                    || codePoint >= 0xE000 && codePoint <= 0xFFFD
                    || codePoint >= 0x10000 && codePoint <= 0x10FFFF) {
                if (sanitized.length() + Character.charCount(codePoint) <= MAX_CELL_TEXT_LENGTH) {
                    sanitized.appendCodePoint(codePoint);
                }
            }
        });
        return sanitized.toString();
    }

    private String columnName(int zeroBasedColumn) {
        StringBuilder name = new StringBuilder();
        int column = zeroBasedColumn + 1;
        while (column > 0) {
            int remainder = (column - 1) % 26;
            name.append((char) ('A' + remainder));
            column = (column - 1) / 26;
        }
        return name.reverse().toString();
    }

    private String describeFilter(SearchStatisticsFilterRequest filter) {
        String dates = (filter.getStartDate() == null ? "不限" : filter.getStartDate()) + " 至 "
                + (filter.getEndDate() == null ? "不限" : filter.getEndDate());
        return dates + "；类型：" + (hasText(filter.getQueryType()) ? typeText(filter.getQueryType()) : "全部")
                + "；状态：" + (hasText(filter.getResultStatus()) ? statusText(filter.getResultStatus()) : "全部")
                + "；关键词：" + (hasText(filter.getKeyword()) ? filter.getKeyword().strip() : "无");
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

    private void writeXmlEntry(ZipOutputStream zip, String name, XmlContent content)
            throws IOException, XMLStreamException {
        zip.putNextEntry(new ZipEntry(name));
        XMLStreamWriter xml = xmlOutputFactory.createXMLStreamWriter(zip, StandardCharsets.UTF_8.name());
        xml.writeStartDocument(StandardCharsets.UTF_8.name(), "1.0");
        content.write(xml);
        xml.writeEndDocument();
        xml.flush();
        zip.closeEntry();
    }

    private void writeType(XMLStreamWriter xml, String element, String firstName, String firstValue,
                           String secondName, String secondValue) throws XMLStreamException {
        xml.writeEmptyElement(element);
        xml.writeAttribute(firstName, firstValue);
        xml.writeAttribute(secondName, secondValue);
    }

    private void writeRelationship(XMLStreamWriter xml, String id, String type, String target)
            throws XMLStreamException {
        xml.writeEmptyElement("Relationship");
        xml.writeAttribute("Id", id);
        xml.writeAttribute("Type", type);
        xml.writeAttribute("Target", target);
    }

    private void writeWorkbookSheet(XMLStreamWriter xml, String name, int sheetId, String relationshipId)
            throws XMLStreamException {
        xml.writeEmptyElement("sheet");
        xml.writeAttribute("name", name);
        xml.writeAttribute("sheetId", Integer.toString(sheetId));
        xml.writeAttribute("r", RELATIONSHIP_NS, "id", relationshipId);
    }

    private void writeNumberFormat(XMLStreamWriter xml, int id, String formatCode) throws XMLStreamException {
        xml.writeEmptyElement("numFmt");
        xml.writeAttribute("numFmtId", Integer.toString(id));
        xml.writeAttribute("formatCode", formatCode);
    }

    private void writeFont(XMLStreamWriter xml, boolean bold, int size, String color) throws XMLStreamException {
        xml.writeStartElement("font");
        if (bold) xml.writeEmptyElement("b");
        xml.writeEmptyElement("sz");
        xml.writeAttribute("val", Integer.toString(size));
        if (color != null) {
            xml.writeEmptyElement("color");
            xml.writeAttribute("rgb", color);
        } else {
            xml.writeEmptyElement("color");
            xml.writeAttribute("theme", "1");
        }
        xml.writeEmptyElement("name");
        xml.writeAttribute("val", "Calibri");
        xml.writeEmptyElement("family");
        xml.writeAttribute("val", "2");
        xml.writeEndElement();
    }

    private void writeFill(XMLStreamWriter xml, String pattern, String color) throws XMLStreamException {
        xml.writeStartElement("fill");
        xml.writeStartElement("patternFill");
        xml.writeAttribute("patternType", pattern);
        if (color != null) {
            xml.writeEmptyElement("fgColor");
            xml.writeAttribute("rgb", color);
            xml.writeEmptyElement("bgColor");
            xml.writeAttribute("indexed", "64");
        }
        xml.writeEndElement();
        xml.writeEndElement();
    }

    private void writeBorder(XMLStreamWriter xml, boolean bottom) throws XMLStreamException {
        xml.writeStartElement("border");
        xml.writeEmptyElement("left");
        xml.writeEmptyElement("right");
        xml.writeEmptyElement("top");
        if (bottom) {
            xml.writeStartElement("bottom");
            xml.writeAttribute("style", "thin");
            xml.writeEmptyElement("color");
            xml.writeAttribute("auto", "1");
            xml.writeEndElement();
        } else {
            xml.writeEmptyElement("bottom");
        }
        xml.writeEmptyElement("diagonal");
        xml.writeEndElement();
    }

    private void writeXf(XMLStreamWriter xml, int numberFormat, int font, int fill, int border,
                         String horizontal, String vertical, boolean wrap) throws XMLStreamException {
        xml.writeStartElement("xf");
        xml.writeAttribute("numFmtId", Integer.toString(numberFormat));
        xml.writeAttribute("fontId", Integer.toString(font));
        xml.writeAttribute("fillId", Integer.toString(fill));
        xml.writeAttribute("borderId", Integer.toString(border));
        xml.writeAttribute("xfId", "0");
        if (numberFormat != 0) xml.writeAttribute("applyNumberFormat", "1");
        if (font != 0) xml.writeAttribute("applyFont", "1");
        if (fill != 0) xml.writeAttribute("applyFill", "1");
        if (border != 0) xml.writeAttribute("applyBorder", "1");
        if (horizontal != null || vertical != null || wrap) {
            xml.writeAttribute("applyAlignment", "1");
            xml.writeEmptyElement("alignment");
            if (horizontal != null) xml.writeAttribute("horizontal", horizontal);
            if (vertical != null) xml.writeAttribute("vertical", vertical);
            if (wrap) xml.writeAttribute("wrapText", "1");
        }
        xml.writeEndElement();
    }

    private enum CellKind {
        TEXT, NUMBER, BLANK
    }

    private record ReportCell(int column, int style, CellKind kind, String value) {
    }

    @FunctionalInterface
    private interface XmlContent {
        void write(XMLStreamWriter xml) throws XMLStreamException;
    }
}
