package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.entity.PayOrderEntity;
import org.jeecg.ai.drama.service.PayService;
import org.jeecg.ai.drama.service.UserService;
import org.jeecg.ai.drama.common.R;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 支付控制器 - 充值 / 会员支付 / 查询 / 通知
 */
@RestController
@RequestMapping("/api")
public class PayController {

    private final PayService payService;
    private final UserService userService;

    public PayController(PayService payService, UserService userService) {
        this.payService = payService;
        this.userService = userService;
    }

    /**
     * POST /api/wallet/recharge - 余额充值
     */
    @PostMapping("/wallet/recharge")
    public R<Map<String, Object>> recharge(@RequestBody Map<String, Object> body,
                                            @RequestAttribute String userId,
                                            @RequestAttribute String username) {
        double amount = body.get("amount") != null ? ((Number) body.get("amount")).doubleValue() : 0;

        try {
            PayOrderEntity order = payService.createRechargeOrder(userId, username, amount);
            Map<String, Object> result = new HashMap<>();
            result.put("orderId", order.getId());
            result.put("amount", order.getAmount());
            return R.ok("订单创建成功", result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * POST /api/pay/vip - 会员支付
     */
    @PostMapping("/pay/vip")
    public R<Map<String, Object>> payVip(@RequestBody Map<String, String> body,
                                          @RequestAttribute String userId,
                                          @RequestAttribute String username) {
        String plan = body.get("plan");
        if (plan == null) {
            return R.badRequest("无效的会员方案");
        }

        try {
            PayOrderEntity order = payService.createVipOrder(userId, username, plan);
            Map<String, Object> result = new HashMap<>();
            result.put("orderId", order.getId());
            result.put("plan", order.getPlan());
            result.put("amount", order.getAmount());
            return R.ok("订单创建成功", result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * GET /api/pay/query - 查询支付状态
     */
    @GetMapping("/pay/query")
    public R<Map<String, Object>> query(@RequestParam String orderId,
                                         @RequestAttribute String userId) {
        PayOrderEntity order = payService.queryOrder(orderId, userId);
        if (order == null) {
            return R.notFound("订单不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("status", order.getStatus());
        result.put("aoid", order.getAoid());
        return R.ok(result);
    }

    /**
     * POST /api/pay/notify - XorPay 异步通知
     */
    @PostMapping("/pay/notify")
    public String notify(@RequestBody Map<String, String> data) {
        payService.handlePayNotify(data);
        return "success";
    }

    /**
     * POST /api/pay/seckill - 秒杀微信支付（创建 XorPay 订单）
     */
    @PostMapping("/pay/seckill")
    public R<Map<String, Object>> paySeckill(@RequestBody Map<String, String> body,
                                              @RequestAttribute String userId,
                                              @RequestAttribute String username) {
        String itemId = body.get("itemId");
        String itemName = body.get("itemName");
        String priceStr = body.get("price");
        if (itemId == null || priceStr == null) {
            return R.badRequest("参数不完整");
        }
        double price;
        try { price = Double.parseDouble(priceStr); } catch (Exception e) { return R.badRequest("价格异常"); }

        try {
            PayOrderEntity order = payService.createSeckillOrder(userId, username, itemId, itemName, price);
            Map<String, Object> result = new HashMap<>();
            result.put("orderId", order.getId());
            result.put("qrcode", order.getQrcode());
            result.put("amount", order.getAmount());
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }
    @PostMapping("/pay/confirm")
    public R<Map<String, Object>> confirm(@RequestBody Map<String, String> body,
                                           @RequestAttribute String userId) {
        String orderId = body.get("orderId");
        if (orderId == null) {
            return R.badRequest("缺少 orderId");
        }

        try {
            PayOrderEntity order = payService.confirmPay(orderId, userId);
            Map<String, Object> result = new HashMap<>();
            result.put("status", order.getStatus());
            if ("success".equals(order.getStatus())) {
                double balance = userService.getBalance(userId);
                result.put("balance", balance);
            }
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }
}
