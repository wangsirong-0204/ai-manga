package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 点赞记录实体
 */
@Data
@TableName("sys_drama_like")
public class DramaLikeEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 作品 ID */
    private String dramaId;

    /** 点赞用户 ID */
    private String userId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
