package com.tcm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.Data;

/**
 * 技师排班（半小时粒度）
 */
@Data
@TableName("schedule")
public class Schedule {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 技师 */
    private Long therapistId;

    /** 日期 */
    private LocalDate workDate;

    /** 开始 */
    private LocalTime startTime;

    /** 结束 */
    private LocalTime endTime;

    /** 0 可约 1 已约 2 已锁 3 停用 */
    private Integer status;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 技师姓名（展示用） */
    @TableField(exist = false)
    private String therapistName;

    /** 可做项目（展示用） */
    @TableField(exist = false)
    private String itemNames;

}
