package com.lotus.hazchemassistant.modules.hazchem.controller;

import com.lotus.hazchemassistant.common.result.R;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardCatalogMatch;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.service.HazchemDecisionService;
import com.lotus.hazchemassistant.modules.searchstats.service.SearchQueryRecordingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "危化品智能判定", description = "纯净物 / 混合物危化品目录与进口报关单数据比对")
@RestController
@RequestMapping("/hazchem")
@RequiredArgsConstructor
@Slf4j
public class HazchemDecisionController {

    private static final Map<String, String> ANNOUNCEMENT_FILES = Map.of(
            "2020-129", "customs-notice-2020-129.pdf",
            "2023-29", "customs-notice-2023-29.pdf"
    );

    private final HazchemDecisionService hazchemDecisionService;
    private final SearchQueryRecordingService searchQueryRecordingService;

    @Operation(summary = "纯净物查询：优先匹配《危险化学品目录》，未命中时按商品名称匹配历年进口报关单")
    @PostMapping("/pure/search")
    public R<HazardDecision> searchPure(@Valid @RequestBody PureSearchRequest request) {
        HazardDecision decision = hazchemDecisionService.searchPure(request);
        try {
            searchQueryRecordingService.recordPure(request, decision);
        } catch (Exception e) {
            log.error("纯净物搜索记录写入失败，resultId={}", decision.getId(), e);
        }
        return R.success(decision);
    }

    @Operation(summary = "纯净物品名联想：仅中文关键词按目录品名包含匹配")
    @GetMapping("/pure/suggestions")
    public R<List<HazardCatalogMatch>> suggestPureCatalog(@RequestParam(required = false) String keyword) {
        return R.success(hazchemDecisionService.suggestPureCatalog(keyword));
    }

    @Operation(summary = "混合物查询：商品标准名称优先匹配目录，未命中时再匹配历年进口报关单与主要成分")
    @PostMapping("/mixture/search")
    public R<HazardDecision> searchMixture(@Valid @RequestBody MixtureSearchRequest request) {
        HazardDecision decision = hazchemDecisionService.searchMixture(request);
        try {
            searchQueryRecordingService.recordMixture(request, decision);
        } catch (Exception e) {
            log.error("混合物搜索记录写入失败，resultId={}", decision.getId(), e);
        }
        return R.success(decision);
    }

    @Operation(summary = "预览危化品申报相关公告 PDF")
    @GetMapping(value = "/announcements/{announcementId}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> previewAnnouncement(@PathVariable String announcementId) throws IOException {
        String fileName = ANNOUNCEMENT_FILES.get(announcementId);
        if (fileName == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new ClassPathResource("announcements/" + fileName);
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(resource.contentLength())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(fileName, StandardCharsets.UTF_8).build().toString()
                )
                .body(resource);
    }
}
