package org.jeecg.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @Description: 外部页面统计
 * @Author: jeecg-boot
 * @Date: 2026-06-23
 * @Version: V1.0
 */
@Data
@TableName("external_page_stats")
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "外部页面统计")
public class ExternalPageStats {

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private String id;

    /**
     * 页面名称
     */
    @Excel(name = "页面名称", width = 15)
    @Schema(description = "页面名称")
    private String pageName;

    /**
     * 页面URL
     */
    @Excel(name = "页面URL", width = 30)
    @Schema(description = "页面URL")
    private String pageUrl;

    /**
     * 浏览量
     */
    @Excel(name = "浏览量", width = 10)
    @Schema(description = "浏览量")
    private Integer viewCount;

    /**
     * 营收金额
     */
    @Excel(name = "营收金额", width = 15)
    @Schema(description = "营收金额")
    private BigDecimal revenue;

    /**
     * 订单数
     */
    @Excel(name = "订单数", width = 10)
    @Schema(description = "订单数")
    private Integer orderCount;

    /**
     * 注册数
     */
    @Excel(name = "注册数", width = 10)
    @Schema(description = "注册数")
    private Integer registerCount;

    /**
     * 记录日期
     */
    @Excel(name = "记录日期", width = 15, format = "yyyy-MM-dd")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "记录日期")
    private Date recordDate;

    /**
     * 创建人
     */
    @Excel(name = "创建人", width = 15)
    @Schema(description = "创建人")
    private String createBy;

    /**
     * 创建时间
     */
    @Excel(name = "创建时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private Date createTime;

    /**
     * 更新人
     */
    @Excel(name = "更新人", width = 15)
    @Schema(description = "更新人")
    private String updateBy;

    /**
     * 更新时间
     */
    @Excel(name = "更新时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;
}
