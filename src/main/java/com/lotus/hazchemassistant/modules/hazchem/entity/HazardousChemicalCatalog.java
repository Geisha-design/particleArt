package com.lotus.hazchemassistant.modules.hazchem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("base_hazardous_chemical_catalog")
public class HazardousChemicalCatalog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer serialNo;

    private String chemicalName;

    private String chemicalAlias;

    private String casNo;

    private String hscode;

    private String remark;
}
