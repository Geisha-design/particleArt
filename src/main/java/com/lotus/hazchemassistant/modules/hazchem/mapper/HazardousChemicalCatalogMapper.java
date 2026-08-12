package com.lotus.hazchemassistant.modules.hazchem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lotus.hazchemassistant.modules.hazchem.entity.HazardousChemicalCatalog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HazardousChemicalCatalogMapper extends BaseMapper<HazardousChemicalCatalog> {

    @Select("""
            SELECT id, serial_no, chemical_name, chemical_alias, cas_no, hscode, remark
            FROM base_hazardous_chemical_catalog
            WHERE #{chemicalName} IS NOT NULL
              AND #{chemicalName} != ''
              AND REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_name), ' ', ''), '　', ''), '（', '('), '）', ')'), '［', '['), '］', ']') = #{chemicalName}
            ORDER BY serial_no ASC, id ASC
            LIMIT #{limit}
            """)
    List<HazardousChemicalCatalog> findByExactStandardName(@Param("chemicalName") String chemicalName,
                                                           @Param("limit") int limit);

    @Select("""
            <script>
            SELECT id, serial_no, chemical_name, chemical_alias, cas_no, hscode, remark
            FROM base_hazardous_chemical_catalog
            WHERE
              (
                #{chemicalName} IS NOT NULL
                AND #{chemicalName} != ''
                AND (
                  REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_name), ' ', ''), '　', ''), '（', '('), '）', ')'), '［', '['), '］', ']') = #{chemicalName}
                  OR LEFT(
                    REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_name), ' ', ''), '　', ''), '（', '('), '）', ')'), '［', '['), '］', ']'),
                    CHAR_LENGTH(#{chemicalName}) + 1
                  ) = CONCAT(#{chemicalName}, '[')
                  OR LEFT(
                    REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_name), ' ', ''), '　', ''), '（', '('), '）', ')'), '［', '['), '］', ']'),
                    CHAR_LENGTH(#{chemicalName}) + 1
                  ) = CONCAT(#{chemicalName}, '【')
                )
              )
              OR
              (
                #{chemicalName} IS NOT NULL
                AND #{chemicalName} != ''
                AND chemical_alias IS NOT NULL
                AND LOCATE(
                  CONCAT(';', #{chemicalName}, ';'),
                  CONCAT(
                    ';',
                    REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_alias), ' ', ''), '　', ''), '（', '('), '）', ')'), '；', ';'),
                    ';'
                  )
                ) > 0
              )
              OR
              (
                #{casNo} IS NOT NULL
                AND #{casNo} != ''
                AND REPLACE(UPPER(TRIM(cas_no)), ' ', '') = #{casNo}
              )
            ORDER BY serial_no ASC, id ASC
            LIMIT #{limit}
            </script>
            """)
    List<HazardousChemicalCatalog> findExactMatches(@Param("chemicalName") String chemicalName,
                                                    @Param("casNo") String casNo,
                                                    @Param("limit") int limit);

    @Select("""
            SELECT id, serial_no, chemical_name, chemical_alias, cas_no, hscode, remark
            FROM base_hazardous_chemical_catalog
            WHERE INSTR(chemical_name, #{keyword}) > 0
               OR (chemical_alias IS NOT NULL AND INSTR(chemical_alias, #{keyword}) > 0)
            ORDER BY
              CASE
                WHEN REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_name), ' ', ''), '　', ''), '（', '('), '）', ')'), '［', '['), '］', ']') = #{keyword} THEN 0
                WHEN chemical_alias IS NOT NULL
                  AND LOCATE(
                    CONCAT(';', #{keyword}, ';'),
                    CONCAT(
                      ';',
                      REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(chemical_alias), ' ', ''), '　', ''), '（', '('), '）', ')'), '；', ';'),
                      ';'
                    )
                  ) > 0 THEN 1
                WHEN INSTR(chemical_name, #{keyword}) > 0 THEN 2
                ELSE 3
              END,
              serial_no ASC,
              id ASC
            """)
    List<HazardousChemicalCatalog> findChineseNameOrAliasContains(@Param("keyword") String keyword);
}
