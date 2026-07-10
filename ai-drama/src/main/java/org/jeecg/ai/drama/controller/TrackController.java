package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.service.ReportService;
import org.springframework.web.bind.annotation.*;

/**
 * 页面统计控制器 - 前端页面浏览量（PV）上报
 */
@RestController
@RequestMapping("/api/track")
public class TrackController {

    private final ReportService reportService;

    public TrackController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * POST /api/track/pv - 上报页面浏览量
     * 前端在每次页面加载时调用
     */
    @PostMapping("/pv")
    public R<Void> trackPageView() {
        reportService.reportPageView();
        return R.ok();
    }

    /**
     * GET /api/track/pv - 兼容 GET 请求（图片方式上报）
     */
    @GetMapping("/pv")
    public R<Void> trackPageViewGet(@RequestParam(required = false) String page) {
        reportService.reportPageView();
        return R.ok();
    }
}
