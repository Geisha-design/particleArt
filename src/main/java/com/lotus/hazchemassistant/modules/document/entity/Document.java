package com.lotus.hazchemassistant.modules.document.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lotus.hazchemassistant.common.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档元数据
 * 正文 content 字段建立 MySQL FULLTEXT 全文索引用于检索
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("doc_document")
@Schema(description = "文档")
public class Document extends BaseEntity {

    @TableId
    @Schema(description = "文档ID")
    private Long id;

    @Schema(description = "文档标题")
    private String title;

    @Schema(description = "原始文件名")
    private String fileName;

    @Schema(description = "OSS 对象 key")
    private String objectKey;

    @Schema(description = "文件类型/扩展名")
    private String fileType;

    @Schema(description = "文件大小(字节)")
    private Long fileSize;

    @Schema(description = "标签，逗号分隔")
    private String tags;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "文档正文(由 Tika 提取，用于全文索引)")
    private String content;

    @Schema(description = "摘要")
    private String summary;

    @Schema(description = "上传者ID")
    private Long ownerId;
}
