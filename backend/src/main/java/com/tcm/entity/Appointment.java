package com.tcm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 预约单
 */
@Data
@TableName("appointment")
public class Appointment {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约号 */
    private String appointNo;

    /** 顾客 */
    private Long customerId;

    /** 技师 */
    private Long therapistId;

    /** 项目 */
    private Long itemId;

    /** 占用时段 */
    private Long scheduleId;

    /** 扣次疗程卡 */
    private Long cardId;

    /** 预约日期 */
    private LocalDate appointDate;

    /** 0 待服务 1 已完成 2 已取消 3 已爽约 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

    /** 顾客姓名 */
    @TableField(exist = false)
    private String customerName;

    /** 顾客手机 */
    @TableField(exist = false)
    private String customerPhone;

    /** 技师姓名 */
    @TableField(exist = false)
    private String therapistName;

    /** 项目名称 */
    @TableField(exist = false)
    private String itemName;

    /** 疗程卡号 */
    @TableField(exist = false)
    private String cardNo;

    /** 时段文本 */
    @TableField(exist = false)
    private String slotText;

    /** 项目时长 */
    @TableField(exist = false)
    private Integer itemDuration;

}
