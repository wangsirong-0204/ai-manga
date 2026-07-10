package org.jeecg.ai.drama.common;

import lombok.Getter;
import lombok.ToString;

/**
 * 会员套餐定义
 */
@Getter
@ToString
public enum VipPlanInfo {

    MONTHLY("monthly", "月卡会员", 29.9, 30, "🌙"),
    QUARTERLY("quarterly", "季卡会员", 69.9, 90, "☀️"),
    YEARLY("yearly", "年卡会员", 199.9, 365, "👑");

    private final String code;
    private final String name;
    private final double price;
    private final int durationDays;
    private final String icon;

    VipPlanInfo(String code, String name, double price, int durationDays, String icon) {
        this.code = code;
        this.name = name;
        this.price = price;
        this.durationDays = durationDays;
        this.icon = icon;
    }

    public static VipPlanInfo fromCode(String code) {
        for (VipPlanInfo plan : values()) {
            if (plan.code.equals(code)) return plan;
        }
        return null;
    }
}
