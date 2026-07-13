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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "危化品智能判定", description = "单质 / 混合物危化品目录与进口报关单数据比对")
@RestController
@RequestMapping("/hazchem")
@RequiredArgsConstructor
public class HazchemDecisionController {

    private final HazchemDecisionService hazchemDecisionService;

    @Operation(summary = "单质查询：按商品正式学名、别名或CAS号匹配《危险化学品目录》")
    @PostMapping("/pure/search")
    public R<HazardDecision> searchPure(@Valid @RequestBody PureSearchRequest request) {
        return R.success(hazchemDecisionService.searchPure(request));
    }

    @Operation(summary = "混合物查询：按商品名称匹配历年进口报关单，按主要成分匹配《危险化学品目录》")
    @PostMapping("/mixture/search")
    public R<HazardDecision> searchMixture(@Valid @RequestBody MixtureSearchRequest request) {
        return R.success(hazchemDecisionService.searchMixture(request));
    }
}
