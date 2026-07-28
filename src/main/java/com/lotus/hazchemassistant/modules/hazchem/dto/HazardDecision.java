package com.lotus.hazchemassistant.modules.hazchem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "危化品智能判定结果")
public class HazardDecision {

    @Schema(description = "本次查询ID")
    private String id;

    @Schema(description = "查询类型: pure/mixture", example = "pure")
    private String type;

    @Schema(description = "商品名称或查询关键词")
    private String title;

    @Schema(description = "结果状态: safe/warning/danger/unknown", example = "danger")
    private String status;

    @Schema(description = "判定结论")
    private String conclusion;

    @Schema(description = "风险等级展示文案")
    private String riskLevel;

    @Schema(description = "查询时间")
    private String queryTime;

    @Schema(description = "CAS号")
    private String casNo;

    @Schema(description = "参考HS编码")
    private String hsCode;

    @Schema(description = "数据来源")
    private String source;

    @Schema(description = "命中依据摘要")
    private String matchedCatalog;

    @Schema(description = "本次查询命中的目录档案")
    private HazardCatalogMatch catalogMatch;

    @Schema(description = "混合物主要成分判定明细")
    private List<HazardComponentResult> components;

    @Schema(description = "申报提示")
    private List<String> declarationTips;

    @Schema(description = "相关公告")
    private List<HazardAnnouncement> announcements;

    @Schema(description = "数据更新时间")
    private String updatedAt;
}
