package org.jeecg.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.system.entity.ExternalPageStats;
import org.jeecg.modules.system.service.IExternalPageStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * @Description: 外部页面统计
 * @Author: jeecg-boot
 * @Date: 2026-06-23
 * @Version: V1.0
 */
@Slf4j
@Tag(name = "外部页面统计")
@RestController
@RequestMapping("/pageStats")
public class ExternalPageStatsController extends JeecgController<ExternalPageStats, IExternalPageStatsService> {

    @Autowired
    private IExternalPageStatsService externalPageStatsService;

    /**
     * 外部页面上报浏览/营收（公开接口，无需登录）
     */
    @Operation(summary = "外部页面-上报数据")
    @PostMapping(value = "/report")
    public Result<?> report(
            @RequestParam(name = "pageName") String pageName,
            @RequestParam(name = "pageUrl", required = false) String pageUrl,
            @RequestParam(name = "revenue", required = false) BigDecimal revenue,
            @RequestParam(name = "orderCount", required = false) Integer orderCount,
            @RequestParam(name = "registerCount", required = false) Integer registerCount) {
        externalPageStatsService.report(pageName, pageUrl, revenue, orderCount, registerCount);
        return Result.ok("上报成功");
    }

    /**
     * 分页列表查询
     */
    @AutoLog(value = "外部页面统计-分页列表查询")
    @Operation(summary = "外部页面统计-分页列表查询")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(
            ExternalPageStats externalPageStats,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        QueryWrapper<ExternalPageStats> queryWrapper = QueryGenerator.initQueryWrapper(externalPageStats, request.getParameterMap());
        Page<ExternalPageStats> page = new Page<>(pageNo, pageSize);
        IPage<ExternalPageStats> pageList = externalPageStatsService.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    /**
     * 汇总数据
     */
    @Operation(summary = "外部页面统计-汇总数据")
    @GetMapping(value = "/summary")
    public Result<?> summary() {
        Map<String, Object> result = new HashMap<>();

        // 总览
        Long totalViewCount = externalPageStatsService.findTotalViewCount();
        Long totalRevenue = externalPageStatsService.findTotalRevenue();
        result.put("totalViewCount", totalViewCount);
        result.put("totalRevenue", totalRevenue);

        // 今日
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date dayStart = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date dayEnd = cal.getTime();

        Long todayViewCount = externalPageStatsService.findTodayViewCount(dayStart, dayEnd);
        Long todayRevenue = externalPageStatsService.findTodayRevenue(dayStart, dayEnd);
        result.put("todayViewCount", todayViewCount);
        result.put("todayRevenue", todayRevenue);

        return Result.ok(result);
    }

    /**
     * 趋势数据
     */
    @Operation(summary = "外部页面统计-趋势数据")
    @GetMapping(value = "/trend")
    public Result<?> trend(
            @RequestParam(name = "startDate", required = false) String startDateStr,
            @RequestParam(name = "endDate", required = false) String endDateStr) {
        // 默认最近7天
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        Date endDate = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, -6);
        Date startDate = cal.getTime();

        if (startDateStr != null && endDateStr != null) {
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                startDate = sdf.parse(startDateStr);
                endDate = sdf.parse(endDateStr);
                cal.setTime(endDate);
                cal.add(Calendar.DAY_OF_MONTH, 1);
                endDate = cal.getTime();
            } catch (Exception e) {
                log.warn("日期参数解析失败，使用默认7天范围", e);
            }
        }

        return Result.ok(externalPageStatsService.findTrend(startDate, endDate));
    }

    /**
     * 通过id查询
     */
    @AutoLog(value = "外部页面统计-通过id查询")
    @Operation(summary = "外部页面统计-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<?> queryById(@RequestParam(name = "id") String id) {
        ExternalPageStats stats = externalPageStatsService.getById(id);
        return Result.ok(stats);
    }

    /**
     * 导出excel
     */
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, ExternalPageStats externalPageStats) {
        return super.exportXls(request, externalPageStats, ExternalPageStats.class, "外部页面统计");
    }

    /**
     * 通过excel导入数据
     */
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, ExternalPageStats.class);
    }
}
