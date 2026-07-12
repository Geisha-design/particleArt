package com.lotus.hazchemassistant.modules.document.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档搜索结果视图（不含完整正文，含命中片段/高亮）
 */
@Data
@Schema(description = "文档视图")
public class DocumentVO {

    @Schema(description = "文档ID")
    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "文件类型")
    private String fileType;

    @Schema(description = "文件大小(字节)")
    private Long fileSize;

    @Schema(description = "标签")
    private String tags;

    @Schema(description = "摘要/命中片段")
    private String summary;

    @Schema(description = "相关度评分")
    private Double score;

    @Schema(description = "上传时间")
    private LocalDateTime createTime;
}
