package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 秒杀商品实体
 */
@Data
@TableName("sys_seckill_item")
public class SeckillItemEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 商品名称 */
    private String name;

    /** 秒杀价格 */
    private Double price;

    /** 原始价格 */
    private Double originalPrice;

    /** 总库存 */
    private Integer stock;

    /** 版本号（乐观锁 CAS） */
    private Integer version;

    /** 秒杀开始时间 */
    private LocalDateTime startTime;

    /** 秒杀结束时间 */
    private LocalDateTime endTime;

    /** 活动状态 0-未开始 1-进行中 2-已结束 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
