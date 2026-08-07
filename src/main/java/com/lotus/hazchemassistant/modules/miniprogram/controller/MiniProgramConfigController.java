package com.lotus.hazchemassistant.modules.miniprogram.controller;

import com.lotus.hazchemassistant.common.result.R;
import com.lotus.hazchemassistant.modules.miniprogram.config.MiniProgramProperties;
import com.lotus.hazchemassistant.modules.miniprogram.dto.MiniProgramConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "小程序配置", description = "小程序公开展示配置")
@RestController
@RequestMapping("/mini-program")
@RequiredArgsConstructor
public class MiniProgramConfigController {

    private final MiniProgramProperties miniProgramProperties;

    @Operation(summary = "获取小程序公开配置")
    @GetMapping("/config")
    public R<MiniProgramConfigVO> getConfig() {
        return R.success(new MiniProgramConfigVO(miniProgramProperties.isShowTestVersion()));
    }
}
