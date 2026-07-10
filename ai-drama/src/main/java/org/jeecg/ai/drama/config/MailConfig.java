package org.jeecg.ai.drama.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 邮件配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "mail")
public class MailConfig {
    private String host;
    private int port;
    private boolean secure;
    private String user;
    private String pass;
    private String from;
}
