package com.lotus.hazchemassistant.modules.searchstats.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lotus.hazchemassistant.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("search_query_component")
public class SearchQueryComponent extends BaseEntity {

    @TableId
    private Long id;
    private Long searchRecordId;
    private Integer sortNo;
    private String componentName;
    private String casNo;
    private BigDecimal contentPercent;
    private String normalizedKey;
    private Boolean matched;
    private String statusLabel;
}
