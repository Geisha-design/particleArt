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
            WHERE #{productName} IS NOT NULL
              AND #{productName} != ''
              AND REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
            """)
    int countByProductName(@Param("productName") String productName);

    @Select("""
            SELECT COUNT(1)
            FROM import_dangerous_chemical_samples
            WHERE
              (
                #{productName} IS NOT NULL
                AND #{productName} != ''
                AND REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
              )
              OR
              (
                #{hsCode} IS NOT NULL
                AND CHAR_LENGTH(#{hsCode}) >= 8
                AND REPLACE(TRIM(code_ts), ' ', '') LIKE CONCAT(#{hsCode}, '%')
              )
            """)
    int countByProductNameOrHsCode(@Param("productName") String productName,
                                   @Param("hsCode") String hsCode);

    @Select("""
            SELECT DISTINCT g_name
            FROM import_dangerous_chemical_samples
            WHERE
              (
                #{productName} IS NOT NULL
                AND #{productName} != ''
                AND REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
              )
              OR
              (
                #{hsCode} IS NOT NULL
                AND CHAR_LENGTH(#{hsCode}) >= 8
                AND REPLACE(TRIM(code_ts), ' ', '') LIKE CONCAT(#{hsCode}, '%')
              )
            ORDER BY g_name ASC
            LIMIT #{limit}
            """)
    List<String> findDistinctProductNamesByProductNameOrHsCode(@Param("productName") String productName,
                                                               @Param("hsCode") String hsCode,
                                                               @Param("limit") int limit);

    @Select("""
            SELECT id, code_ts, iq_code, g_name, g_model, product_char_code, ung_g_name
            FROM import_dangerous_chemical_samples
            WHERE
              (
                #{productName} IS NOT NULL
                AND #{productName} != ''
                AND REPLACE(REPLACE(REPLACE(REPLACE(TRIM(g_name), ' ', ''), '　', ''), '（', '('), '）', ')') = #{productName}
              )
              OR
              (
                #{hsCode} IS NOT NULL
                AND CHAR_LENGTH(#{hsCode}) >= 8
                AND REPLACE(TRIM(code_ts), ' ', '') LIKE CONCAT(#{hsCode}, '%')
              )
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<ImportDangerousChemicalSample> findExamplesByProductNameOrHsCode(@Param("productName") String productName,
                                                                          @Param("hsCode") String hsCode,
                                                                          @Param("limit") int limit);
}
