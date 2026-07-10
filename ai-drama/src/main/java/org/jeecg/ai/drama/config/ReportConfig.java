package org.jeecg.ai.drama.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 数据上报配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "report")
public class ReportConfig {
    private String url = "http://localhost:8080/jeecg-boot/pageStats/report";
    private String pageName = "AI短剧工坊";
    private String pageUrl = "http://localhost:3002";
}
