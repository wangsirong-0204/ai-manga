package org.jeecg.modules.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.system.entity.ExternalPageStats;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @Description: 外部页面统计 服务接口
 * @Author: jeecg-boot
 * @Date: 2026-06-23
 */
public interface IExternalPageStatsService extends IService<ExternalPageStats> {

    /**
     * 上报浏览/营收数据
     */
    void report(String pageName, String pageUrl, java.math.BigDecimal revenue);

    /**
     * 上报完整数据（含订单数、注册数）
     */
    void report(String pageName, String pageUrl, java.math.BigDecimal revenue,
                Integer orderCount, Integer registerCount);

    /**
     * 获取总浏览量
     */
    Long findTotalViewCount();

    /**
     * 获取总营收
     */
    Long findTotalRevenue();

    /**
     * 获取今日浏览量
     */
    Long findTodayViewCount(Date dayStart, Date dayEnd);

    /**
     * 获取今日营收
     */
    Long findTodayRevenue(Date dayStart, Date dayEnd);

    /**
     * 获取趋势数据
     */
    List<Map<String, Object>> findTrend(Date dayStart, Date dayEnd);
}
