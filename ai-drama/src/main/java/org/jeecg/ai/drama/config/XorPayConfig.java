package org.jeecg.ai.drama.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * XorPay 支付配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "xorpay")
public class XorPayConfig {
    private String aid;
    private String secret;
}
