package org.jeecg.ai.drama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 短剧作品实体
 */
@Data
@TableName("sys_drama")
public class DramaEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String userId;

    /** 短剧标题 */
    private String title;

    /** 元信息（风格标签 · 类型 · X 幕 | 约 X 分钟） */
    private String meta;

    /** 用户输入的创作提示词 */
    private String prompt;

    /** 剧本原始内容（JSON） */
    private String scriptContent;

    /** 分镜图片信息（JSON） */
    private String sceneImagesJson;

    /** scenes JSON */
    private String scenesJson;

    /** draft / published */
    private String status;

    /** 点赞数 */
    private Integer likesCount;

    /** 作者昵称（非数据库字段，用于广场显示） */
    @TableField(exist = false)
    private String nickname;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updatedAt;
}
