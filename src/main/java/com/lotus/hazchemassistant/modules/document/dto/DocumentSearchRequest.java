package com.lotus.hazchemassistant.modules.document.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "文档搜索请求")
public class DocumentSearchRequest {

    @Schema(description = "关键词（匹配标题/正文/标签）", example = "报关单 HS编码")
    private String keyword;

    @Schema(description = "文件类型过滤", example = "pdf")
    private String fileType;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "当前页", example = "1")
    private long current = 1;

    @Schema(description = "每页条数", example = "10")
    private long size = 10;
}
