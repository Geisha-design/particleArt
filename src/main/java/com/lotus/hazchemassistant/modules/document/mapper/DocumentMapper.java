package com.lotus.hazchemassistant.modules.document.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lotus.hazchemassistant.modules.document.dto.DocumentVO;
import com.lotus.hazchemassistant.modules.document.entity.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DocumentMapper extends BaseMapper<Document> {

    /**
     * 基于 MySQL FULLTEXT 全文索引的检索（布尔模式 + 相关度评分）
     *
     * @param page         分页对象
     * @param keyword      已转换为布尔模式语法的关键词（可为空）
     * @param fileType     文件类型过滤（可为空）
     * @param categoryId   分类过滤（可为空）
     */
    IPage<DocumentVO> searchByFullText(IPage<DocumentVO> page,
                                       @Param("keyword") String keyword,
                                       @Param("fileType") String fileType,
                                       @Param("categoryId") Long categoryId);
}
