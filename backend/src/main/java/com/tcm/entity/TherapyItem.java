package com.tcm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 理疗项目
 */
@Data
@TableName("therapy_item")
public class TherapyItem {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 项目名称 */
    private String name;

    /** 分类：推拿/针灸/艾灸/拔罐/外治 */
    private String category;

    /** 单次时长（分钟） */
    private Integer duration;

    /** 单次价格 */
    private BigDecimal price;

    /** 适用症状 */
    private String indication;

    /** 项目配图 */
    private String cover;

    /** 项目介绍 */
    private String intro;

    /** 1 上架 0 下架 */
    private Integer status;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

    /** 配图访问地址 */
    @TableField(exist = false)
    private String coverUrl;

}
