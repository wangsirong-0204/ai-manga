package org.jeecg.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.system.entity.ExternalPageStats;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @Description: 外部页面统计 Mapper 接口
 * @Author: jeecg-boot
 * @Date: 2026-06-23
 */
public interface ExternalPageStatsMapper extends BaseMapper<ExternalPageStats> {

    /**
     * 获取总浏览量
     */
    Long findTotalViewCount();

    /**
     * 获取总营收
     */
    BigDecimal findTotalRevenue();

    /**
     * 获取今日浏览量
     */
    Long findTodayViewCount(@Param("dayStart") Date dayStart, @Param("dayEnd") Date dayEnd);

    /**
     * 获取今日营收
     */
    BigDecimal findTodayRevenue(@Param("dayStart") Date dayStart, @Param("dayEnd") Date dayEnd);

    /**
     * 按日期范围获取趋势数据
     */
    List<Map<String, Object>> findTrend(@Param("dayStart") Date dayStart, @Param("dayEnd") Date dayEnd, @Param("dbType") String dbType);
}
