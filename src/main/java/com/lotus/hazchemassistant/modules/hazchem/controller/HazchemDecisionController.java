package com.lotus.hazchemassistant.modules.hazchem.controller;

import com.lotus.hazchemassistant.common.result.R;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.service.HazchemDecisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "危化品智能判定", description = "单质 / 混合物危化品目录与进口报关单数据比对")
@RestController
@RequestMapping("/hazchem")
@RequiredArgsConstructor
public class HazchemDecisionController {

    private static final Map<String, String> ANNOUNCEMENT_FILES = Map.of(
            "2020-129", "customs-notice-2020-129.pdf",
            "2023-29", "customs-notice-2023-29.pdf"
    );

    private final HazchemDecisionService hazchemDecisionService;

    @Operation(summary = "单质查询：优先匹配《危险化学品目录》，未命中时按商品名称匹配历年进口报关单")
    @PostMapping("/pure/search")
    public R<HazardDecision> searchPure(@Valid @RequestBody PureSearchRequest request) {
        return R.success(hazchemDecisionService.searchPure(request));
    }

    @Operation(summary = "混合物查询：按商品名称匹配历年进口报关单，按主要成分匹配《危险化学品目录》")
    @PostMapping("/mixture/search")
    public R<HazardDecision> searchMixture(@Valid @RequestBody MixtureSearchRequest request) {
        return R.success(hazchemDecisionService.searchMixture(request));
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
