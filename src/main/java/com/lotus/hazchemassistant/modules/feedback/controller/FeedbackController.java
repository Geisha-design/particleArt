package com.lotus.hazchemassistant.modules.feedback.controller;

import com.lotus.hazchemassistant.common.result.R;
import com.lotus.hazchemassistant.modules.feedback.dto.FeedbackSubmitRequest;
import com.lotus.hazchemassistant.modules.feedback.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "使用反馈", description = "微信小程序使用反馈提交")
@RestController
@RequestMapping("/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "提交使用反馈")
    @PostMapping
    public R<Void> submit(@Valid @RequestBody FeedbackSubmitRequest request) {
        feedbackService.submit(request);
        return R.success();
    }
}
