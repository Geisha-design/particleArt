package com.lotus.hazchemassistant.modules.searchstats.controller;

import com.lotus.hazchemassistant.common.result.PageResult;
import com.lotus.hazchemassistant.common.result.R;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsFilterRequest;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsOverview;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Tag(name = "搜索数据统计", description = "后台搜索明细、汇总统计与Excel报表导出")
@RestController
@RequestMapping("/search-statistics")
@RequiredArgsConstructor
public class SearchStatisticsController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SearchStatisticsService searchStatisticsService;

    @Operation(summary = "分页查询搜索记录与组合成分明细")
    @PostMapping("/records")
    public R<PageResult<SearchRecordVO>> records(@Valid @RequestBody SearchStatisticsFilterRequest request) {
        return R.success(searchStatisticsService.records(request));
    }

    @Operation(summary = "查询搜索总览、趋势、热门搜索与热门组合")
    @PostMapping("/overview")
    public R<SearchStatisticsOverview> overview(@Valid @RequestBody SearchStatisticsFilterRequest request) {
        return R.success(searchStatisticsService.overview(request));
    }

    @Operation(summary = "按筛选条件导出搜索统计Excel报表，最多20000条")
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@Valid @RequestBody SearchStatisticsFilterRequest request) {
        byte[] report = searchStatisticsService.export(request);
        String filename = "搜索数据统计_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_MEDIA_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        headers.setContentLength(report.length);
        return ResponseEntity.ok().headers(headers).body(report);
    }
}
