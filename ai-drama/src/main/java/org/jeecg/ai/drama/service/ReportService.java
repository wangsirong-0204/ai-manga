package org.jeecg.ai.drama.service;

/**
 * 数据上报服务（上报到 JeecgBoot 统计平台）
 */
public interface ReportService {

    /** 上报注册事件 */
    void reportRegister();

    /** 上报营收 */
    void reportRevenue(double amount);

    /** 上报页面浏览量 */
    void reportPageView();

    /** 上报新订单 */
    void reportOrder(double amount, String type);

    /** 上报自定义事件 */
    void report(String pageName, String pageUrl, Double revenue, Integer orderCount, Integer registerCount);
}
