package org.jeecg.ai.drama.service.impl;

import org.jeecg.ai.drama.config.ReportConfig;
import org.jeecg.ai.drama.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 数据上报实现（上报到 JeecgBoot 统计平台）
 * 每个上报请求都是异步的，不影响主流程
 */
@Service
public class ReportServiceImpl implements ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportServiceImpl.class);

    private final ReportConfig config;
    private final RestTemplate restTemplate;

    /** 当前会话 PV 计数（内存累计，定期上报） */
    private final AtomicLong pageViewCounter = new AtomicLong(0);
    private final AtomicLong registerCounter = new AtomicLong(0);
    private final AtomicLong revenueCounter = new AtomicLong(0);
    private final AtomicLong orderCounter = new AtomicLong(0);

    public ReportServiceImpl(ReportConfig config) {
        this.config = config;
        this.restTemplate = new RestTemplate();
    }

    @Override
    @Async
    public void reportRegister() {
        registerCounter.incrementAndGet();
        report(config.getPageName(), config.getPageUrl(), null, null, 1);
    }

    @Override
    @Async
    public void reportRevenue(double amount) {
        revenueCounter.addAndGet(Math.round(amount * 100));
        report(config.getPageName(), config.getPageUrl(), amount, null, null);
    }

    @Override
    @Async
    public void reportPageView() {
        pageViewCounter.incrementAndGet();
        report(config.getPageName(), config.getPageUrl(), null, null, null);
    }

    @Override
    @Async
    public void reportOrder(double amount, String type) {
        orderCounter.incrementAndGet();
        // 同时上报营收 + 订单数
        report(config.getPageName(), config.getPageUrl(), amount, 1, null);
    }

    @Override
    @Async
    public void report(String pageName, String pageUrl, Double revenue,
                       Integer orderCount, Integer registerCount) {
        try {
            StringBuilder body = new StringBuilder();
            body.append("pageName=").append(URLEncoder.encode(pageName, "UTF-8"));
            body.append("&pageUrl=").append(URLEncoder.encode(pageUrl, "UTF-8"));
            if (revenue != null) {
                body.append("&revenue=").append(String.format("%.2f", revenue));
            }
            if (orderCount != null) {
                body.append("&orderCount=").append(orderCount);
            }
            if (registerCount != null) {
                body.append("&registerCount=").append(registerCount);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            HttpEntity<String> entity = new HttpEntity<>(body.toString(), headers);

            String resp = restTemplate.postForObject(config.getUrl(), entity, String.class);
            log.debug("[Jeecg上报] 成功 pageName={} revenue={} orders={} registers={} response={}",
                    pageName, revenue, orderCount, registerCount, resp);
        } catch (Exception e) {
            log.warn("[Jeecg上报] 失败 pageName={} error={}", pageName, e.getMessage());
        }
    }

    /** 获取当前累计的 PV 数（用于定时汇总上报） */
    public long getAndResetPageViews() {
        return pageViewCounter.getAndSet(0);
    }

    public long getAndResetRegisters() {
        return registerCounter.getAndSet(0);
    }

    public long getAndResetRevenue() {
        return revenueCounter.getAndSet(0);
    }

    public long getAndResetOrders() {
        return orderCounter.getAndSet(0);
    }
}
