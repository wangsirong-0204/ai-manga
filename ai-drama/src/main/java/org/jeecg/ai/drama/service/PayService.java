package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.PayOrderEntity;

import java.util.Map;

public interface PayService {

    /** 创建充值订单 */
    PayOrderEntity createRechargeOrder(String userId, String username, double amount);

    /** 创建会员支付订单 */
    PayOrderEntity createVipOrder(String userId, String username, String plan);

    /** 创建秒杀支付订单（微信扫码） */
    PayOrderEntity createSeckillOrder(String userId, String username, String itemId, String itemName, double price);

    /** 查询订单状态 */
    PayOrderEntity queryOrder(String orderId, String userId);

    /** XorPay 异步通知处理 */
    void handlePayNotify(Map<String, String> data);

    /** 确认支付 */
    PayOrderEntity confirmPay(String orderId, String userId);
}
