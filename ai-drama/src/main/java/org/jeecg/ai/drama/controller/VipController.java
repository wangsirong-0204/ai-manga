package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.VipPlanInfo;
import org.jeecg.ai.drama.entity.MembershipEntity;
import org.jeecg.ai.drama.service.MembershipService;
import org.jeecg.ai.drama.service.UserService;
import org.jeecg.ai.drama.common.R;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 会员控制器 - 方案查询 / 开通 / 状态查询
 */
@RestController
@RequestMapping("/api/vip")
public class VipController {

    private final MembershipService membershipService;
    private final UserService userService;

    public VipController(MembershipService membershipService, UserService userService) {
        this.membershipService = membershipService;
        this.userService = userService;
    }

    /**
     * GET /api/vip/plans - 获取会员方案列表
     */
    @GetMapping("/plans")
    public R<Map<String, Object>> plans() {
        return R.ok(membershipService.getVipPlans());
    }

    /**
     * POST /api/vip/subscribe - 开通会员（余额支付/微信支付）
     */
    @PostMapping("/subscribe")
    public R<Map<String, Object>> subscribe(@RequestBody Map<String, String> body,
                                             @RequestAttribute String userId,
                                             @RequestAttribute String username) {
        String plan = body.get("plan");
        String payment = body.get("payment");

        if (plan == null || VipPlanInfo.fromCode(plan) == null) {
            return R.badRequest("无效的会员方案");
        }
        if (payment == null || (!"balance".equals(payment) && !"wechat".equals(payment))) {
            return R.badRequest("请选择支付方式");
        }

        try {
            MembershipEntity membership = membershipService.subscribe(userId, username, plan, payment);
            double balance = userService.getBalance(userId);

            Map<String, Object> result = new HashMap<>();
            Map<String, Object> membershipInfo = new HashMap<>();
            membershipInfo.put("isActive", "active".equals(membership.getStatus()));
            membershipInfo.put("plan", membership.getPlan());
            membershipInfo.put("expireAt", membership.getExpireAt());
            membershipInfo.put("status", membership.getStatus());
            result.put("membership", membershipInfo);
            result.put("balance", balance);

            String msg = "balance".equals(payment) ? "余额支付成功" : "微信支付成功";
            return R.ok(msg + "！" + VipPlanInfo.fromCode(plan).getName() + "已生效", result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * GET /api/vip/status - 查询我的会员状态+余额
     */
    @GetMapping("/status")
    public R<Map<String, Object>> status(@RequestAttribute String userId) {
        MembershipEntity membership = membershipService.getMembership(userId);
        double balance = userService.getBalance(userId);
        int points = userService.getPoints(userId);

        Map<String, Object> result = new HashMap<>();
        if (membership != null) {
            Map<String, Object> m = new HashMap<>();
            m.put("isActive", "active".equals(membership.getStatus()));
            m.put("plan", membership.getPlan());
            m.put("expireAt", membership.getExpireAt());
            m.put("status", membership.getStatus());
            result.put("membership", m);
        } else {
            Map<String, Object> m = new HashMap<>();
            m.put("isActive", false);
            m.put("plan", null);
            m.put("expireAt", null);
            m.put("status", "none");
            result.put("membership", m);
        }
        result.put("balance", balance);
        result.put("points", points);
        return R.ok(result);
    }
}
