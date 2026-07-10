package org.jeecg.ai.drama.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.PayOrderEntity;
import org.jeecg.ai.drama.mapper.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 管理端统计控制器 — 从本地数据库实时查询数据总览
 */
@RestController
@RequestMapping("/api/admin")
public class AdminStatsController {

    private final UserMapper userMapper;
    private final PayOrderMapper payOrderMapper;
    private final PointsOrderMapper pointsOrderMapper;

    public AdminStatsController(UserMapper userMapper, PayOrderMapper payOrderMapper,
                                 PointsOrderMapper pointsOrderMapper) {
        this.userMapper = userMapper;
        this.payOrderMapper = payOrderMapper;
        this.pointsOrderMapper = pointsOrderMapper;
    }

    /**
     * GET /api/admin/stats — 数据总览
     */
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        Map<String, Object> result = new LinkedHashMap<>();

        // 用户统计
        long totalUsers = userMapper.selectCount(null);
        result.put("totalUsers", totalUsers);

        // 支付订单统计
        long totalOrders = payOrderMapper.selectCount(null);
        long successOrders = payOrderMapper.selectCount(
                new QueryWrapper<PayOrderEntity>().eq("status", "success"));

        double totalRevenue = payOrderMapper.selectList(
                new QueryWrapper<PayOrderEntity>().eq("status", "success"))
                .stream().mapToDouble(o -> o.getAmount() != null ? o.getAmount() : 0.0).sum();

        long rechargeOrders = payOrderMapper.selectCount(
                new QueryWrapper<PayOrderEntity>().eq("type", "recharge").eq("status", "success"));
        long vipOrders = payOrderMapper.selectCount(
                new QueryWrapper<PayOrderEntity>().eq("type", "vip").eq("status", "success"));

        result.put("totalOrders", totalOrders);
        result.put("successOrders", successOrders);
        result.put("rechargeOrders", rechargeOrders);
        result.put("vipOrders", vipOrders);
        result.put("totalRevenue", Math.round(totalRevenue * 100) / 100.0);

        // 积分兑换统计
        long totalExchanges = pointsOrderMapper.selectCount(null);
        result.put("totalExchanges", totalExchanges);

        // 用户积分总量
        int totalPoints = userMapper.selectList(null).stream()
                .mapToInt(u -> u.getPoints() != null ? u.getPoints() : 0).sum();
        result.put("totalUserPoints", totalPoints);

        return R.ok(result);
    }
}
