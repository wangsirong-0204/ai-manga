package org.jeecg.ai.drama.interceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.util.IpUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IP 封禁拦截器 - 防暴力破解
 */
@Component
public class IpBanInterceptor implements HandlerInterceptor {

    private final Map<String, IpRecord> attempts = new ConcurrentHashMap<>();
    private final Map<String, Long> bans = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String ip = IpUtil.getClientIp(request);

        // 检查是否被封禁
        Long banTime = bans.get(ip);
        if (banTime != null) {
            if (System.currentTimeMillis() - banTime < 3_600_000) {
                response.setStatus(429);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，IP 已被临时封禁，请 1 小时后重试\"}");
                return false;
            }
            bans.remove(ip);
        }

        // 记录请求次数
        long now = System.currentTimeMillis();
        IpRecord record = attempts.computeIfAbsent(ip, k -> new IpRecord(now, 0));
        if (now - record.windowStart > 60_000) {
            record.windowStart = now;
            record.count = 1;
        } else {
            record.count++;
        }

        if (record.count > 10) {
            bans.put(ip, now);
            attempts.remove(ip);
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，IP 已被临时封禁，请 1 小时后重试\"}");
            return false;
        }

        return true;
    }

    private static class IpRecord {
        long windowStart;
        int count;

        IpRecord(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
