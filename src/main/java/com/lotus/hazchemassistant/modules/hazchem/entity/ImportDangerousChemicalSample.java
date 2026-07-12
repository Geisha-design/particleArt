package com.lotus.hazchemassistant.modules.hazchem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("import_dangerous_chemical_samples")
public class ImportDangerousChemicalSample {

    @TableId(type = IdType.INPUT)
    private Integer id;

    private String codeTs;

    private String iqCode;

    private String gName;

    private String gModel;

    private String productCharCode;

    private String ungGName;
}
