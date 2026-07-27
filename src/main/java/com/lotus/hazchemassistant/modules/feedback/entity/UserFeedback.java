package com.lotus.hazchemassistant.modules.feedback.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lotus.hazchemassistant.common.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_feedback")
@Schema(description = "用户使用反馈")
public class UserFeedback extends BaseEntity {

    @TableId
    @Schema(description = "反馈ID")
    private Long id;

    @Schema(description = "反馈内容")
    private String content;

    @Schema(description = "联系方式")
    private String contact;

    @Schema(description = "反馈来源")
    private String source;
}
