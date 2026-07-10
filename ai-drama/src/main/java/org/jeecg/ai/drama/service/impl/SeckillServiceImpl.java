package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.jeecg.ai.drama.entity.SeckillItemEntity;
import org.jeecg.ai.drama.entity.SeckillOrderEntity;
import org.jeecg.ai.drama.mapper.SeckillItemMapper;
import org.jeecg.ai.drama.mapper.SeckillOrderMapper;
import org.jeecg.ai.drama.service.PayService;
import org.jeecg.ai.drama.service.SeckillService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀服务实现
 *
 * 三层防护：
 * 1. Redis + Lua 脚本 — 内存级预检（库存 + 一人一单），原子执行
 * 2. Redisson 分布式锁 — 集群模式下保一人一单，防止批量刷单
 * 3. MySQL 乐观锁（CAS）— 真正扣库存时用 version 机制防超卖
 */
@Service
public class SeckillServiceImpl implements SeckillService {

    private static final String STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String USERS_KEY_PREFIX = "seckill:users:";
    private static final String LOCK_KEY_PREFIX = "seckill:lock:";

    private final SeckillItemMapper seckillItemMapper;
    private final SeckillOrderMapper seckillOrderMapper;
    private final PayService payService;
    private final StringRedisTemplate redisTemplate;
    private final RedissonClient redissonClient;

    private DefaultRedisScript<Long> precheckScript;

    public SeckillServiceImpl(SeckillItemMapper seckillItemMapper,
                              SeckillOrderMapper seckillOrderMapper,
                              PayService payService,
                              StringRedisTemplate redisTemplate,
                              RedissonClient redissonClient) {
        this.seckillItemMapper = seckillItemMapper;
        this.seckillOrderMapper = seckillOrderMapper;
        this.payService = payService;
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
    }

    @PostConstruct
    public void init() {
        precheckScript = new DefaultRedisScript<>();
        precheckScript.setLocation(new ClassPathResource("lua/seckill_precheck.lua"));
        precheckScript.setResultType(Long.class);
    }

    @Override
    public List<SeckillItemEntity> listItems() {
        return seckillItemMapper.selectList(
                new QueryWrapper<SeckillItemEntity>()
                        .eq("status", 1)
                        .orderByDesc("created_at"));
    }

    @Override
    public SeckillItemEntity getItem(String itemId) {
        return seckillItemMapper.selectById(itemId);
    }

    @Override
    public Map<String, Object> seckill(String itemId, String userId, String username) {
        // ========== 1. Lua 预检（Redis 原子检查） ==========
        Long precheck = redisTemplate.execute(precheckScript,
                Arrays.asList(STOCK_KEY_PREFIX + itemId, USERS_KEY_PREFIX + itemId),
                userId);

        if (precheck == null || precheck == -2) {
            return error("秒杀已结束，库存不足");
        }
        if (precheck == -1) {
            return error("您已经抢购过该商品，一人一单");
        }

        // ========== 2. Redisson 分布式锁（集群一人一单） ==========
        String lockKey = LOCK_KEY_PREFIX + itemId + ":" + userId;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            // 等待 3 秒，锁持有 10 秒自动释放
            if (!lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                return error("系统繁忙，请重试");
            }

            // 双检：拿到锁后再次确认用户没下过单
            SeckillOrderEntity existing = seckillOrderMapper.selectOne(
                    new QueryWrapper<SeckillOrderEntity>()
                            .eq("item_id", itemId)
                            .eq("user_id", userId));
            if (existing != null) {
                return error("您已经抢购过该商品，一人一单");
            }

            // ========== 3. CAS 乐观锁扣库存（防超卖） ==========
            SeckillItemEntity item = seckillItemMapper.selectById(itemId);
            if (item == null || item.getStock() <= 0) {
                return error("秒杀已结束，库存不足");
            }

            // 尝试 CAS 扣减，失败则重试（自旋）
            boolean casSuccess = false;
            int retries = 3;
            for (int i = 0; i < retries; i++) {
                int affected = seckillItemMapper.casDeductStock(item.getId(), item.getVersion());
                if (affected > 0) {
                    casSuccess = true;
                    break;
                }
                // 重试前重新读取最新 version
                item = seckillItemMapper.selectById(item.getId());
                if (item == null || item.getStock() <= 0) {
                    break;
                }
            }

            if (!casSuccess) {
                return error("秒杀已结束，库存不足");
            }

            // ========== 4. 创建秒杀订单 + 支付单 ==========
            SeckillOrderEntity order = new SeckillOrderEntity();
            order.setItemId(itemId);
            order.setUserId(userId);
            order.setUsername(username);
            order.setPrice(item.getPrice());
            order.setStatus(0); // 待支付
            order.setCreatedAt(LocalDateTime.now());
            seckillOrderMapper.insert(order);

            // ========== 5. 创建 XorPay 微信支付单 ==========
            org.jeecg.ai.drama.entity.PayOrderEntity payOrder = payService.createSeckillOrder(
                    userId, username, itemId, item.getName(), item.getPrice());

            // ========== 6. 同步 Redis ==========
            // 标记用户已抢购
            redisTemplate.opsForSet().add(USERS_KEY_PREFIX + itemId, userId);
            // 递减库存缓存
            redisTemplate.opsForValue().decrement(STOCK_KEY_PREFIX + itemId);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("orderId", order.getId());
            result.put("payOrderId", payOrder.getId());
            result.put("qrcode", payOrder.getQrcode());
            result.put("itemName", item.getName());
            result.put("price", item.getPrice());
            return result;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error("系统繁忙，请重试");
        } finally {
            // 释放锁（只释放当前线程持有的锁）
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public Map<String, Object> queryResult(String itemId, String userId) {
        SeckillOrderEntity order = seckillOrderMapper.selectOne(
                new QueryWrapper<SeckillOrderEntity>()
                        .eq("item_id", itemId)
                        .eq("user_id", userId));

        Map<String, Object> result = new LinkedHashMap<>();
        if (order != null) {
            result.put("success", true);
            result.put("orderId", order.getId());
            result.put("status", order.getStatus());
        } else {
            result.put("success", false);
            result.put("message", "未查询到订单");
        }
        return result;
    }

    /**
     * 定时释放超时未支付的秒杀订单（每 30 秒执行一次）
     * 超时时间：15 分钟
     */
    @Scheduled(fixedRate = 30_000)
    public void releaseExpiredOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(15);
        List<SeckillOrderEntity> expired = seckillOrderMapper.findExpiredOrders(deadline);
        for (SeckillOrderEntity order : expired) {
            try {
                // 标记订单为已取消
                int updated = seckillOrderMapper.cancelOrder(order.getId());
                if (updated == 0) continue; // 已被其他线程处理

                // CAS 回补库存
                SeckillItemEntity item = seckillItemMapper.selectById(order.getItemId());
                if (item != null) {
                    int released = seckillItemMapper.casReleaseStock(item.getId(), item.getVersion());
                    if (released > 0) {
                        // 同步回补 Redis 库存
                        redisTemplate.opsForValue().increment(STOCK_KEY_PREFIX + order.getItemId(), 1);
                    }
                }

                // 移除用户抢购标记（允许重新抢购）
                redisTemplate.opsForSet().remove(USERS_KEY_PREFIX + order.getItemId(), order.getUserId());
            } catch (Exception e) {
                // 单个失败不影响其他订单
            }
        }
        if (!expired.isEmpty()) {
            System.out.println("[秒杀] 已释放 " + expired.size() + " 个超时未支付订单的库存");
        }
    }

    private Map<String, Object> error(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", msg);
        return result;
    }
}
