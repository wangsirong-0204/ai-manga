package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.PointsOrderEntity;
import org.jeecg.ai.drama.mapper.PointsOrderMapper;
import org.jeecg.ai.drama.service.BloomFilterService;
import org.jeecg.ai.drama.service.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 积分商城控制器 - 积分兑换、浏览商品、查询积分
 *
 * 防重复下单策略：
 * 1. 前端生成 idempotentKey（唯一请求标识）传过来
 * 2. Token 校验：用 idempotentKey 查缓存/数据库，已存在则直接返回已有结果
 * 3. 数据库兜底：sys_points_order.idempotent_key 字段有唯一索引，重复插入抛 DuplicateKeyException
 */
@RestController
@RequestMapping("/api/points")
public class PointsShopController {

    /** 商品：兑换 DeepSeek Token（1000 tokens = 10 积分） */
    private static final List<Map<String, Object>> SHOP_ITEMS;

    static {
        SHOP_ITEMS = new ArrayList<>();
        SHOP_ITEMS.add(item("token_1k", "DeepSeek Token 1000", 10, "1000 DeepSeek tokens，可用于短剧生成的 API 调用"));
        SHOP_ITEMS.add(item("token_5k", "DeepSeek Token 5000", 40, "5000 DeepSeek tokens，适合批量生成"));
        SHOP_ITEMS.add(item("token_20k", "DeepSeek Token 20000", 150, "20000 DeepSeek tokens，性价比之选"));
        SHOP_ITEMS.add(item("token_100k", "DeepSeek Token 100000", 600, "100000 DeepSeek tokens，长期使用更划算"));
    }

    private static Map<String, Object> item(String id, String name, int price, String desc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("price", price);
        m.put("description", desc);
        return m;
    }

    private final UserService userService;
    private final PointsOrderMapper pointsOrderMapper;
    private final BloomFilterService bloomFilterService;

    public PointsShopController(UserService userService, PointsOrderMapper pointsOrderMapper,
                                BloomFilterService bloomFilterService) {
        this.userService = userService;
        this.pointsOrderMapper = pointsOrderMapper;
        this.bloomFilterService = bloomFilterService;
    }

    /**
     * GET /api/points/shop - 积分商城商品列表
     */
    @GetMapping("/shop")
    public R<List<Map<String, Object>>> shop() {
        return R.ok(SHOP_ITEMS);
    }

    /**
     * GET /api/points/my - 查询我的积分
     */
    @GetMapping("/my")
    public R<Map<String, Object>> myPoints(@RequestAttribute String userId) {
        int points = userService.getPoints(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("points", points);
        return R.ok(result);
    }

    /**
     * GET /api/points/orders - 查询兑换记录
     */
    @GetMapping("/orders")
    public R<List<PointsOrderEntity>> orders(@RequestAttribute String userId) {
        List<PointsOrderEntity> list = pointsOrderMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<PointsOrderEntity>()
                        .eq("user_id", userId)
                        .orderByDesc("created_at"));
        return R.ok(list);
    }

    /**
     * POST /api/points/exchange - 积分兑换商品
     * body: { "itemId": "token_1k", "idempotentKey": "前端生成的唯一标识(uuid)" }
     *
     * 幂等保证：idempotentKey + 数据库唯一索引
     */
    @PostMapping("/exchange")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> exchange(@RequestBody Map<String, String> body,
                                            @RequestAttribute String userId,
                                            @RequestAttribute String username,
                                            @RequestAttribute String role) {
        String itemId = body.get("itemId");
        String idempotentKey = body.get("idempotentKey");

        if (itemId == null) {
            return R.badRequest("请选择要兑换的商品");
        }
        if (idempotentKey == null || idempotentKey.trim().isEmpty()) {
            return R.badRequest("缺少 idempotentKey（幂等键），请刷新页面重试");
        }

        // ========== 1. Token 校验 + Bloom filter 守卫：幂等键肯定不存在则跳过 DB ==========
        if (bloomFilterService.mightContainIdempotentKey(idempotentKey)) {
            PointsOrderEntity existing = pointsOrderMapper.findByIdempotentKey(idempotentKey);
            if (existing != null) {
                // 已兑换成功，直接返回已有结果，不做重复扣减
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("orderId", existing.getId());
                result.put("itemId", existing.getItemId());
                result.put("itemName", existing.getItemName());
                result.put("spentPoints", existing.getPointsCost());
                result.put("remainingPoints", userService.getPoints(userId));
                result.put("message", "此订单已兑换成功，无需重复提交");
                return R.ok("兑换成功", result);
            }
        }

        // ========== 2. 查找商品 ==========
        Map<String, Object> item = null;
        for (Map<String, Object> i : SHOP_ITEMS) {
            if (itemId.equals(i.get("id"))) {
                item = i;
                break;
            }
        }
        if (item == null) {
            return R.badRequest("商品不存在");
        }

        int price = (int) item.get("price");
        int userPoints = userService.getPoints(userId);
        if (userPoints < price) {
            return R.badRequest("积分不足，还差 " + (price - userPoints) + " 积分");
        }

        // ========== 3. 扣减积分 ==========
        userService.deductPoints(userId, price);

        // ========== 4. 写入订单（唯一索引兜底防重） ==========
        PointsOrderEntity order = new PointsOrderEntity();
        order.setUserId(userId);
        order.setItemId(itemId);
        order.setItemName((String) item.get("name"));
        order.setPointsCost(price);
        order.setIdempotentKey(idempotentKey);
        order.setStatus("completed");
        order.setCreatedAt(LocalDateTime.now());

        try {
            pointsOrderMapper.insert(order);
            // 新增幂等键同步到 Bloom filter
            bloomFilterService.putIdempotentKey(idempotentKey);
        } catch (DuplicateKeyException e) {
            // 数据库唯一索引拦截：说明这个 idempotentKey 已被插入
            // 把刚才扣的积分还回去
            userService.addPoints(userId, price);
            // 返回已有订单结果
            PointsOrderEntity retry = pointsOrderMapper.findByIdempotentKey(idempotentKey);
            Map<String, Object> result = new LinkedHashMap<>();
            if (retry != null) {
                result.put("orderId", retry.getId());
                result.put("itemId", retry.getItemId());
                result.put("itemName", retry.getItemName());
                result.put("spentPoints", retry.getPointsCost());
            }
            result.put("remainingPoints", userService.getPoints(userId));
            result.put("message", "订单已存在，无需重复提交");
            return R.ok("兑换成功", result);
        }

        // ========== 5. 返回成功 ==========
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("itemId", itemId);
        result.put("itemName", item.get("name"));
        result.put("spentPoints", price);
        result.put("remainingPoints", userPoints - price);
        result.put("idempotentKey", idempotentKey);
        result.put("message", "兑换成功！" + item.get("name") + " 已发放到您的账户");

        return R.ok("兑换成功", result);
    }
}
