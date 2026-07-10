package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分兑换订单实体
 */
@Data
@TableName("sys_points_order")
public class PointsOrderEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String userId;

    private String itemId;

    private String itemName;

    private Integer pointsCost;

    /** 幂等键（前端生成的唯一标识，数据库唯一索引） */
    private String idempotentKey;

    /** completed / refunded */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
