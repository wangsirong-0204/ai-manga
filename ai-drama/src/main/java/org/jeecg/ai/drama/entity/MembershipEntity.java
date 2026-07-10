package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员信息实体
 */
@Data
@TableName("sys_membership")
public class MembershipEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String userId;

    private String username;

    /** monthly / quarterly / yearly */
    private String plan;

    /** active / expired */
    private String status;

    private LocalDateTime expireAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updatedAt;
}
