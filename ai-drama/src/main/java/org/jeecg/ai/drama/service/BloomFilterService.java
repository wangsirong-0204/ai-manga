package org.jeecg.ai.drama.service;

import com.google.common.base.Charsets;
import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;
import org.jeecg.ai.drama.mapper.PointsOrderMapper;
import org.jeecg.ai.drama.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * 布隆过滤器服务 — 为存在性检查类查询提供前置守卫。
 * <p>
 * 原则：Bloom filter 只用于"一定不存在"的短路径，<b>绝不</b>替代数据库查询的正确性。
 * mightContain=false → 100% 不存在，可直接短路；
 * mightContain=true  → 可能存在，必须继续走数据库。
 */
@Service
public class BloomFilterService {

    private static final Logger log = LoggerFactory.getLogger(BloomFilterService.class);

    private static final int EXPECTED_USERS = 10_000;
    private static final int EXPECTED_ORDERS = 100_000;
    private static final double FPP = 0.01;

    private BloomFilter<String> usernameFilter;
    private BloomFilter<String> emailFilter;
    private BloomFilter<String> userIdFilter;
    private BloomFilter<String> idempotentKeyFilter;

    private final UserMapper userMapper;
    private final PointsOrderMapper pointsOrderMapper;

    public BloomFilterService(UserMapper userMapper, PointsOrderMapper pointsOrderMapper) {
        this.userMapper = userMapper;
        this.pointsOrderMapper = pointsOrderMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        log.info("[BloomFilter] 开始预加载数据...");
        usernameFilter = BloomFilter.create(Funnels.stringFunnel(Charsets.UTF_8), EXPECTED_USERS, FPP);
        emailFilter = BloomFilter.create(Funnels.stringFunnel(Charsets.UTF_8), EXPECTED_USERS, FPP);
        userIdFilter = BloomFilter.create(Funnels.stringFunnel(Charsets.UTF_8), EXPECTED_USERS, FPP);
        idempotentKeyFilter = BloomFilter.create(Funnels.stringFunnel(Charsets.UTF_8), EXPECTED_ORDERS, FPP);

        // 加载用户名
        try {
            List<String> usernames = userMapper.selectAllUsernames();
            usernames.forEach(usernameFilter::put);
            log.info("[BloomFilter] 已加载 {} 个用户名", usernames.size());
        } catch (Exception e) {
            log.error("[BloomFilter] 加载用户名失败", e);
        }

        // 加载邮箱
        try {
            List<String> emails = userMapper.selectAllEmails();
            emails.forEach(emailFilter::put);
            log.info("[BloomFilter] 已加载 {} 个邮箱", emails.size());
        } catch (Exception e) {
            log.error("[BloomFilter] 加载邮箱失败", e);
        }

        // 加载用户ID
        try {
            List<String> ids = userMapper.selectAllUserIds();
            ids.forEach(userIdFilter::put);
            log.info("[BloomFilter] 已加载 {} 个用户ID", ids.size());
        } catch (Exception e) {
            log.error("[BloomFilter] 加载用户ID失败", e);
        }

        // 加载幂等键
        try {
            List<String> keys = pointsOrderMapper.selectAllIdempotentKeys();
            keys.forEach(idempotentKeyFilter::put);
            log.info("[BloomFilter] 已加载 {} 个幂等键", keys.size());
        } catch (Exception e) {
            log.error("[BloomFilter] 加载幂等键失败", e);
        }

        log.info("[BloomFilter] 数据预加载完成");
    }

    // ==================== 查询守卫 ====================

    public boolean mightContainUsername(String username) {
        return usernameFilter.mightContain(username);
    }

    public boolean mightContainEmail(String email) {
        return emailFilter.mightContain(email);
    }

    public boolean mightContainUserId(String userId) {
        return userIdFilter.mightContain(userId);
    }

    public boolean mightContainIdempotentKey(String key) {
        return idempotentKeyFilter.mightContain(key);
    }

    // ==================== 增量更新 ====================

    public void putUsername(String username) {
        usernameFilter.put(username);
    }

    public void putEmail(String email) {
        emailFilter.put(email);
    }

    public void putUserId(String userId) {
        userIdFilter.put(userId);
    }

    public void putIdempotentKey(String key) {
        idempotentKeyFilter.put(key);
    }
}
