package com.lotus.hazchemassistant.modules.searchstats.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchComponentVO;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryComponent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SearchQueryComponentMapper extends BaseMapper<SearchQueryComponent> {

    List<SearchComponentVO> selectByRecordIds(@Param("recordIds") List<Long> recordIds);
}
