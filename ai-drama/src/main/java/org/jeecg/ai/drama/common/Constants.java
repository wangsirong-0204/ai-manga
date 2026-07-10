package org.jeecg.ai.drama.common;

/**
 * 系统常量
 */
public interface Constants {

    /** 用户角色 */
    String ROLE_ADMIN = "admin";
    String ROLE_USER = "user";

    /** 会员套餐 */
    interface VipPlan {
        String MONTHLY = "monthly";
        String QUARTERLY = "quarterly";
        String YEARLY = "yearly";
    }

    /** 会员状态 */
    interface MembershipStatus {
        String ACTIVE = "active";
        String EXPIRED = "expired";
        String NONE = "none";
    }

    /** 订单类型 */
    interface OrderType {
        String RECHARGE = "recharge";
        String VIP = "vip";
        String SECKILL = "seckill";
    }

    /** 订单状态 */
    interface OrderStatus {
        String PENDING = "pending";
        String SUCCESS = "success";
        String FAILED = "failed";
    }

    /** 支付方式 */
    interface PaymentMethod {
        String BALANCE = "balance";
        String WECHAT = "wechat";
    }

    /** 验证码有效期（毫秒） */
    long CODE_EXPIRE_MS = 600_000;
    long CODE_RESEND_MS = 60_000;

    /** Token */
    String ACCESS_TOKEN_EXPIRE = "15m";
    String REFRESH_TOKEN_EXPIRE = "7d";
    int REFRESH_TOKEN_EXPIRE_MS = 7 * 24 * 3600 * 1000;

    /** IP 封禁 */
    int IP_MAX_ATTEMPTS = 10;
    long IP_WINDOW_MS = 60_000;
    long IP_BAN_MS = 3_600_000;
}
