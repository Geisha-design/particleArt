package com.lotus.hazchemassistant.modules.searchstats.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularCombinationItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.PopularSearchItem;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchRecordVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchStatisticsCountVO;
import com.lotus.hazchemassistant.modules.searchstats.dto.SearchTrendPoint;
import com.lotus.hazchemassistant.modules.searchstats.entity.SearchQueryRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SearchQueryRecordMapper extends BaseMapper<SearchQueryRecord> {

    IPage<SearchRecordVO> selectRecordPage(IPage<SearchRecordVO> page,
                                            @Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime,
                                            @Param("queryType") String queryType,
                                            @Param("resultStatus") String resultStatus,
                                            @Param("keyword") String keyword);

    SearchStatisticsCountVO selectCounts(@Param("startTime") LocalDateTime startTime,
                                          @Param("endTime") LocalDateTime endTime,
                                          @Param("queryType") String queryType,
                                          @Param("resultStatus") String resultStatus,
                                          @Param("keyword") String keyword);

    List<SearchTrendPoint> selectTrend(@Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime,
                                       @Param("queryType") String queryType,
                                       @Param("resultStatus") String resultStatus,
                                       @Param("keyword") String keyword);

    List<PopularSearchItem> selectTopSearches(@Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime,
                                              @Param("queryType") String queryType,
                                              @Param("resultStatus") String resultStatus,
                                              @Param("keyword") String keyword,
                                              @Param("limit") int limit);

    List<PopularCombinationItem> selectTopCombinations(@Param("startTime") LocalDateTime startTime,
                                                        @Param("endTime") LocalDateTime endTime,
                                                        @Param("queryType") String queryType,
                                                        @Param("resultStatus") String resultStatus,
                                                        @Param("keyword") String keyword,
                                                        @Param("limit") int limit);

    List<SearchRecordVO> selectRecordsForExport(@Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime,
                                                 @Param("queryType") String queryType,
                                                 @Param("resultStatus") String resultStatus,
                                                 @Param("keyword") String keyword,
                                                 @Param("limit") int limit);
}
