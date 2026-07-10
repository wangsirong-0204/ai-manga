package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 秒杀订单实体
 */
@Data
@TableName("sys_seckill_order")
public class SeckillOrderEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 秒杀商品 ID */
    private String itemId;

    /** 用户 ID */
    private String userId;

    /** 用户名 */
    private String username;

    /** 秒杀价格 */
    private Double price;

    /** 订单状态 0-待支付 1-已支付 2-已取消 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
