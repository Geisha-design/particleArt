package com.lotus.hazchemassistant.modules.feedback.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "使用反馈提交请求")
public class FeedbackSubmitRequest {

    @NotBlank(message = "请填写反馈内容")
    @Size(max = 500, message = "反馈内容不能超过500字")
    @Schema(description = "反馈内容", example = "希望查询结果可以增加更多申报示例")
    private String content;

    @Size(max = 100, message = "联系方式不能超过100字")
    @Schema(description = "联系方式（选填）", example = "example@example.com")
    private String contact;
}
