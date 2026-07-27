package com.lotus.hazchemassistant.modules.searchstats.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lotus.hazchemassistant.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("search_query_record")
public class SearchQueryRecord extends BaseEntity {

    @TableId
    private Long id;
    private String resultId;
    private String queryType;
    private String queryText;
    private String normalizedQueryText;
    private String productName;
    private String combinationSummary;
    private String combinationKey;
    private String searchKeyHash;
    private Integer componentCount;
    private String resultTitle;
    private String resultStatus;
    private String riskLevel;
    private String matchedSummary;
    private String source;
}
