package com.lotus.hazchemassistant.modules.hazchem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lotus.hazchemassistant.modules.hazchem.entity.ImportDangerousChemicalSample;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ImportDangerousChemicalSampleMapper extends BaseMapper<ImportDangerousChemicalSample> {

    @Select("""
            SELECT COUNT(1)
            FROM import_dangerous_chemical_samples
            WHERE REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
            """)
    int countExactProductName(@Param("productName") String productName);

    @Select("""
            SELECT id, code_ts, iq_code, g_name, g_model, product_char_code, ung_g_name
            FROM import_dangerous_chemical_samples
            WHERE REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<ImportDangerousChemicalSample> findExamplesByProductName(@Param("productName") String productName,
                                                                  @Param("limit") int limit);
}
