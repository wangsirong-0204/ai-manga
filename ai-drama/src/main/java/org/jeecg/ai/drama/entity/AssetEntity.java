package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色资产实体 — 保存用户生成/上传的角色形象图片
 */
@Data
@TableName("sys_asset")
public class AssetEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String userId;

    /** 角色名 */
    private String name;

    /** 图片URL */
    private String imageUrl;

    /** 生成的prompt */
    private String prompt;

    /** ai / upload / save */
    private String source;

    /** 来源短剧ID */
    private String dramaId;

    /** 来源短剧标题 */
    private String dramaTitle;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
