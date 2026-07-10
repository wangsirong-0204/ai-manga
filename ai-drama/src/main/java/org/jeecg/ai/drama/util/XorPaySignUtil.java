package org.jeecg.ai.drama.util;

import org.springframework.util.DigestUtils;

/**
 * XorPay 签名工具
 */
public class XorPaySignUtil {

    /**
     * 生成 XorPay 签名：md5(name + pay_type + price + order_id + notify_url + app_secret)
     */
    public static String sign(String name, String payType, String price,
                              String orderId, String notifyUrl, String appSecret) {
        String raw = name + payType + price + orderId + notifyUrl + appSecret;
        return DigestUtils.md5DigestAsHex(raw.getBytes()).toLowerCase();
    }
}
