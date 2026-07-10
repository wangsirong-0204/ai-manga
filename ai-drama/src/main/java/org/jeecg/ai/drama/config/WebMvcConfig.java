package org.jeecg.ai.drama.config;

import org.jeecg.ai.drama.interceptor.AuthInterceptor;
import org.jeecg.ai.drama.interceptor.IpBanInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置 - 注册拦截器
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final IpBanInterceptor ipBanInterceptor;

    public WebMvcConfig(AuthInterceptor authInterceptor, IpBanInterceptor ipBanInterceptor) {
        this.authInterceptor = authInterceptor;
        this.ipBanInterceptor = ipBanInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // IP 封禁（仅注册和登录接口）
        registry.addInterceptor(ipBanInterceptor)
                .addPathPatterns("/api/auth/register", "/api/auth/login", "/api/auth/sendCode");

        // JWT 认证
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/sendCode",
                        "/api/auth/refresh",
                        "/api/vip/plans",
                        "/api/pay/notify",
                        "/api/track/pv",
                        "/api/points/shop",
                        "/api/drama/public",
                        "/api/drama/public/**",
                        "/api/seckill/items",
                        "/api/seckill/item/**"
                );
    }
}
