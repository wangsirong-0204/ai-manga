package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@TableName("sys_user")
public class UserEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String username;

    private String password;

    private String nickname;

    private String email;

    /** admin / user */
    private String role;

    /** 账户余额 */
    private Double balance;

    /** 积分 */
    private Integer points;

    /** 作品ID列表（逗号分隔） */
    private String dramaIds;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
