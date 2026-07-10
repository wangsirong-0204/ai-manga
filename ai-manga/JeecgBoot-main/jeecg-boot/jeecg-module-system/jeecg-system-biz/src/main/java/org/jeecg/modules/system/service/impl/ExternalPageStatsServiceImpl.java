package org.jeecg.modules.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.util.CommonUtils;
import org.jeecg.modules.system.entity.ExternalPageStats;
import org.jeecg.modules.system.mapper.ExternalPageStatsMapper;
import org.jeecg.modules.system.service.IExternalPageStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @Description: 外部页面统计 服务实现类
 * @Author: jeecg-boot
 * @Date: 2026-06-23
 */
@Service
public class ExternalPageStatsServiceImpl extends ServiceImpl<ExternalPageStatsMapper, ExternalPageStats> implements IExternalPageStatsService {

    @Autowired
    private ExternalPageStatsMapper externalPageStatsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(String pageName, String pageUrl, BigDecimal revenue) {
        report(pageName, pageUrl, revenue, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(String pageName, String pageUrl, BigDecimal revenue,
                       Integer orderCount, Integer registerCount) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String todayStr = sdf.format(new Date());

        // 查找当天该页面的记录
        LambdaQueryWrapper<ExternalPageStats> query = new LambdaQueryWrapper<>();
        query.eq(ExternalPageStats::getPageName, pageName)
             .eq(ExternalPageStats::getRecordDate, todayStr);
        ExternalPageStats stats = this.getOne(query);

        if (stats != null) {
            // 存在则累加
            stats.setViewCount(stats.getViewCount() == null ? 1 : stats.getViewCount() + 1);
            if (revenue != null) {
                BigDecimal currentRevenue = stats.getRevenue() == null ? BigDecimal.ZERO : stats.getRevenue();
                stats.setRevenue(currentRevenue.add(revenue));
            }
            if (orderCount != null) {
                stats.setOrderCount(stats.getOrderCount() == null ? orderCount : stats.getOrderCount() + orderCount);
            }
            if (registerCount != null) {
                stats.setRegisterCount(stats.getRegisterCount() == null ? registerCount : stats.getRegisterCount() + registerCount);
            }
            this.updateById(stats);
        } else {
            // 不存在则新建
            stats = new ExternalPageStats();
            stats.setPageName(pageName);
            stats.setPageUrl(pageUrl);
            stats.setViewCount(1);
            stats.setRevenue(revenue != null ? revenue : BigDecimal.ZERO);
            stats.setOrderCount(orderCount != null ? orderCount : 0);
            stats.setRegisterCount(registerCount != null ? registerCount : 0);
            try {
                stats.setRecordDate(new SimpleDateFormat("yyyy-MM-dd").parse(todayStr));
            } catch (Exception e) {
                stats.setRecordDate(new Date());
            }
            this.save(stats);
        }
    }

    @Override
    public Long findTotalViewCount() {
        return externalPageStatsMapper.findTotalViewCount();
    }

    @Override
    public Long findTotalRevenue() {
        return externalPageStatsMapper.findTotalRevenue();
    }

    @Override
    public Long findTodayViewCount(Date dayStart, Date dayEnd) {
        return externalPageStatsMapper.findTodayViewCount(dayStart, dayEnd);
    }

    @Override
    public Long findTodayRevenue(Date dayStart, Date dayEnd) {
        return externalPageStatsMapper.findTodayRevenue(dayStart, dayEnd);
    }

    @Override
    public List<Map<String, Object>> findTrend(Date dayStart, Date dayEnd) {
        String dbType = CommonUtils.getDatabaseTypeEnum().getDb();
        return externalPageStatsMapper.findTrend(dayStart, dayEnd, dbType);
    }
}
