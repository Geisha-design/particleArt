package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "危化品申报相关公告")
public class HazardAnnouncement {

    @Schema(description = "公告标题")
    private String title;

    @Schema(description = "发布来源")
    private String source;

    @Schema(description = "公告链接")
    private String url;
}
