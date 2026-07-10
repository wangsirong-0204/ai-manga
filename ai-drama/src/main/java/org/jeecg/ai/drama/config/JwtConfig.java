package org.jeecg.ai.drama.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * JWT 配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {
    private String secret;
    private String refreshSecret;
    private long accessTokenExpireMs = 900_000;       // 15 分钟
    private long refreshTokenExpireMs = 604_800_000;  // 7 天
}
