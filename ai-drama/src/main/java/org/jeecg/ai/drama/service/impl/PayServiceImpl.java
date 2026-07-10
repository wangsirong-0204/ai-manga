package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.ai.drama.common.VipPlanInfo;
import org.jeecg.ai.drama.entity.PayOrderEntity;
import org.jeecg.ai.drama.mapper.PayOrderMapper;
import org.jeecg.ai.drama.service.PayService;
import org.jeecg.ai.drama.service.ReportService;
import org.jeecg.ai.drama.service.MembershipService;
import org.jeecg.ai.drama.service.UserService;
import org.jeecg.ai.drama.util.XorPaySignUtil;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class PayServiceImpl extends ServiceImpl<PayOrderMapper, PayOrderEntity> implements PayService {

    private final MembershipService membershipService;
    private final UserService userService;
    private final ReportService reportService;
    private final org.jeecg.ai.drama.config.XorPayConfig xorPayConfig;
    private final RestTemplate restTemplate;

    /** 支付回调地址 */
    private static final String NOTIFY_URL = "http://localhost:3002/api/pay/notify";

    public PayServiceImpl(MembershipService membershipService,
                          UserService userService,
                          ReportService reportService,
                          org.jeecg.ai.drama.config.XorPayConfig xorPayConfig) {
        this.membershipService = membershipService;
        this.userService = userService;
        this.reportService = reportService;
        this.xorPayConfig = xorPayConfig;
        this.restTemplate = new RestTemplate();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayOrderEntity createRechargeOrder(String userId, String username, double amount) {
        if (amount <= 0) {
            throw new RuntimeException("充值金额必须大于0");
        }
        if (amount > 10000) {
            throw new RuntimeException("单次充值金额不能超过 ¥10,000");
        }

        String orderId = "CZ_" + System.currentTimeMillis() + "_"
                + Long.toHexString(Double.doubleToLongBits(Math.random()));
        String notifyUrl = "http://localhost:3002/api/pay/notify";
        String name = "AI短剧-余额充值";
        String price = String.format("%.2f", amount);

        String sign = XorPaySignUtil.sign(name, "native", price, orderId, notifyUrl, xorPayConfig.getSecret());
        callXorPay(name, "native", price, orderId, notifyUrl, username, sign);

        PayOrderEntity order = new PayOrderEntity();
        order.setId(orderId);
        order.setType("recharge");
        order.setUserId(userId);
        order.setUsername(username);
        order.setAmount(amount);
        order.setStatus("pending");
        order.setCreatedAt(LocalDateTime.now());
        save(order);

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayOrderEntity createVipOrder(String userId, String username, String plan) {
        VipPlanInfo planInfo = VipPlanInfo.fromCode(plan);
        if (planInfo == null) {
            throw new RuntimeException("无效的会员方案");
        }

        String orderId = "VIP_" + System.currentTimeMillis() + "_"
                + Long.toHexString(Double.doubleToLongBits(Math.random()));
        String notifyUrl = "http://localhost:3002/api/pay/notify";
        String name = "AI短剧-" + planInfo.getName();
        String price = String.format("%.2f", planInfo.getPrice());

        String sign = XorPaySignUtil.sign(name, "native", price, orderId, notifyUrl, xorPayConfig.getSecret());
        callXorPay(name, "native", price, orderId, notifyUrl, username, sign);

        PayOrderEntity order = new PayOrderEntity();
        order.setId(orderId);
        order.setType("vip");
        order.setPlan(plan);
        order.setUserId(userId);
        order.setUsername(username);
        order.setAmount(planInfo.getPrice());
        order.setStatus("pending");
        order.setCreatedAt(LocalDateTime.now());
        save(order);

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayOrderEntity createSeckillOrder(String userId, String username, String itemId, String itemName, double price) {
        if (price <= 0) {
            throw new RuntimeException("价格异常");
        }

        String orderId = "SK_" + System.currentTimeMillis() + "_"
                + Long.toHexString(Double.doubleToLongBits(Math.random()));
        String name = "秒杀-" + itemName;
        String priceStr = String.format("%.2f", price);

        String sign = XorPaySignUtil.sign(name, "native", priceStr, orderId, NOTIFY_URL, xorPayConfig.getSecret());
        String xorpayResp = callXorPay(name, "native", priceStr, orderId, NOTIFY_URL, username, sign);

        // 解析 XorPay 响应（JSON 格式），提取二维码
        String qrcode = null;
        String aoid = null;
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> respMap = mapper.readValue(xorpayResp, Map.class);
            if (respMap != null) {
                if (respMap.get("qrcode") != null) qrcode = String.valueOf(respMap.get("qrcode"));
                if (respMap.get("aoid") != null) aoid = String.valueOf(respMap.get("aoid"));
            }
        } catch (Exception ignored) {}

        PayOrderEntity order = new PayOrderEntity();
        order.setId(orderId);
        order.setType("seckill");
        order.setPlan(itemId);
        order.setUserId(userId);
        order.setUsername(username);
        order.setAmount(price);
        order.setAoid(aoid);
        order.setQrcode(qrcode);
        order.setStatus("pending");
        order.setCreatedAt(LocalDateTime.now());
        save(order);

        return order;
    }

    @Override
    public PayOrderEntity queryOrder(String orderId, String userId) {
        return baseMapper.findByOrderIdAndUserId(orderId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handlePayNotify(Map<String, String> data) {
        String orderId = data.get("order_id");
        if (orderId == null) return;
        handlePaySuccess(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayOrderEntity confirmPay(String orderId, String userId) {
        PayOrderEntity order = baseMapper.findByOrderIdAndUserId(orderId, userId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        if ("success".equals(order.getStatus())) {
            return order;
        }
        if ("failed".equals(order.getStatus())) {
            throw new RuntimeException("订单已过期");
        }
        return order;
    }

    /** 支付成功后的业务处理 */
    private void handlePaySuccess(String orderId) {
        PayOrderEntity order = baseMapper.selectById(orderId);
        if (order == null || "success".equals(order.getStatus())) return;

        order.setStatus("success");
        updateById(order);

        if ("recharge".equals(order.getType())) {
            userService.addBalance(order.getUserId(), order.getAmount());
            // 充值赠送积分：每充值 1 元 = 10 积分
            int bonusPoints = (int) Math.floor(order.getAmount() * 10);
            userService.addPoints(order.getUserId(), bonusPoints);
            reportService.reportOrder(order.getAmount(), "recharge");
        } else if ("vip".equals(order.getType())) {
            membershipService.activateVip(order.getUserId(), order.getPlan());
            // 开会员赠送积分：每 1 元 = 10 积分
            int bonusPoints = (int) Math.floor(order.getAmount() * 10);
            userService.addPoints(order.getUserId(), bonusPoints);
            reportService.reportOrder(order.getAmount(), "vip");
        } else if ("seckill".equals(order.getType())) {
            userService.addPoints(order.getUserId(), (int) Math.floor(order.getAmount() * 10));
            reportService.reportOrder(order.getAmount(), "seckill");
        }
    }

    /** 调用 XorPay API */
    private String callXorPay(String name, String payType, String price,
                               String orderId, String notifyUrl, String orderUid, String sign) {
        try {
            String body = "name=" + URLEncoder.encode(name, "UTF-8")
                    + "&pay_type=" + payType
                    + "&price=" + price
                    + "&order_id=" + orderId
                    + "&notify_url=" + URLEncoder.encode(notifyUrl, "UTF-8")
                    + "&order_uid=" + URLEncoder.encode(orderUid, "UTF-8")
                    + "&sign=" + sign;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            String url = "https://xorpay.com/api/pay/" + xorPayConfig.getAid();
            return restTemplate.postForObject(url, entity, String.class);
        } catch (Exception e) {
            throw new RuntimeException("XorPay 请求失败: " + e.getMessage());
        }
    }
}
