package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付订单实体
 */
@Data
@TableName("sys_pay_order")
public class PayOrderEntity {

    @TableId(type = IdType.INPUT)
    private String id;

    /** recharge / vip */
    private String type;

    /** 会员套餐（vip 订单） */
    private String plan;

    private String userId;

    private String username;

    private Double amount;

    /** XorPay 订单号 */
    private String aoid;

    /** 支付二维码 */
    private String qrcode;

    /** pending / success / failed */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
