package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.SeckillItemEntity;
import org.jeecg.ai.drama.mapper.SeckillItemMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 秒杀管理控制器（仅 admin 可操作）
 */
@RestController
@RequestMapping("/api/seckill/admin")
public class SeckillAdminController {

    private final SeckillItemMapper seckillItemMapper;
    private final StringRedisTemplate redisTemplate;

    public SeckillAdminController(SeckillItemMapper seckillItemMapper,
                                  StringRedisTemplate redisTemplate) {
        this.seckillItemMapper = seckillItemMapper;
        this.redisTemplate = redisTemplate;
    }

    /**
     * GET /api/seckill/admin/list — 所有秒杀商品（含已结束）
     */
    @GetMapping("/list")
    public R<List<SeckillItemEntity>> list(@RequestAttribute String role) {
        if (!"admin".equals(role)) return R.unauthorized("无权访问");
        return R.ok(seckillItemMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SeckillItemEntity>()
                        .orderByDesc("created_at")));
    }

    /**
     * POST /api/seckill/admin/create — 创建秒杀商品
     */
    @PostMapping("/create")
    @Transactional(rollbackFor = Exception.class)
    public R<SeckillItemEntity> create(@RequestBody SeckillItemEntity item,
                                        @RequestAttribute String role) {
        if (!"admin".equals(role)) return R.unauthorized("无权访问");
        if (item.getName() == null || item.getName().trim().isEmpty()) {
            return R.badRequest("商品名称不能为空");
        }
        if (item.getPrice() == null || item.getPrice() <= 0) {
            return R.badRequest("价格必须大于 0");
        }
        if (item.getStock() == null || item.getStock() <= 0) {
            return R.badRequest("库存必须大于 0");
        }

        item.setVersion(0);
        item.setStatus(item.getStatus() != null ? item.getStatus() : 0);
        item.setCreatedAt(LocalDateTime.now());
        seckillItemMapper.insert(item);

        // 如果已上架，预热 Redis
        if (item.getStatus() == 1 && item.getStock() > 0) {
            redisTemplate.opsForValue().setIfAbsent("seckill:stock:" + item.getId(),
                    String.valueOf(item.getStock()));
        }

        return R.ok(item);
    }

    /**
     * PUT /api/seckill/admin/update — 更新秒杀商品
     */
    @PutMapping("/update")
    @Transactional(rollbackFor = Exception.class)
    public R<SeckillItemEntity> update(@RequestBody SeckillItemEntity item,
                                        @RequestAttribute String role) {
        if (!"admin".equals(role)) return R.unauthorized("无权访问");
        SeckillItemEntity existing = seckillItemMapper.selectById(item.getId());
        if (existing == null) {
            return R.notFound("商品不存在");
        }

        if (item.getName() != null) existing.setName(item.getName());
        if (item.getPrice() != null) existing.setPrice(item.getPrice());
        if (item.getOriginalPrice() != null) existing.setOriginalPrice(item.getOriginalPrice());
        if (item.getStock() != null) existing.setStock(item.getStock());
        if (item.getStartTime() != null) existing.setStartTime(item.getStartTime());
        if (item.getEndTime() != null) existing.setEndTime(item.getEndTime());
        if (item.getStatus() != null) existing.setStatus(item.getStatus());

        seckillItemMapper.updateById(existing);

        // 同步 Redis 缓存
        syncRedisStock(existing);

        return R.ok(existing);
    }

    /**
     * DELETE /api/seckill/admin/delete/{itemId} — 删除秒杀商品
     */
    @DeleteMapping("/delete/{itemId}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@PathVariable String itemId,
                           @RequestAttribute String role) {
        if (!"admin".equals(role)) return R.unauthorized("无权访问");
        SeckillItemEntity existing = seckillItemMapper.selectById(itemId);
        if (existing == null) {
            return R.notFound("商品不存在");
        }
        seckillItemMapper.deleteById(itemId);
        redisTemplate.delete("seckill:stock:" + itemId);
        redisTemplate.delete("seckill:users:" + itemId);
        return R.ok("删除成功", null);
    }

    /**
     * POST /api/seckill/admin/sync-stock/{itemId} — 手动同步单个 Redis 库存
     */
    @PostMapping("/sync-stock/{itemId}")
    public R<Void> syncStock(@PathVariable String itemId,
                              @RequestAttribute String role) {
        if (!"admin".equals(role)) return R.unauthorized("无权访问");
        SeckillItemEntity item = seckillItemMapper.selectById(itemId);
        if (item == null) {
            return R.notFound("商品不存在");
        }
        syncRedisStock(item);
        return R.ok("同步成功", null);
    }

    private void syncRedisStock(SeckillItemEntity item) {
        String stockKey = "seckill:stock:" + item.getId();
        if (item.getStatus() == 1 && item.getStock() != null && item.getStock() > 0) {
            redisTemplate.opsForValue().set(stockKey, String.valueOf(item.getStock()));
        } else if (item.getStatus() != 1) {
            redisTemplate.delete(stockKey);
        } else {
            redisTemplate.opsForValue().set(stockKey, "0");
        }
    }
}
