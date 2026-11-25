package com.tcm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 服务记录（核销即生成）
 */
@Data
@TableName("service_record")
public class ServiceRecord {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联预约 */
    private Long appointmentId;

    /** 扣次卡 */
    private Long cardId;

    /** 技师 */
    private Long therapistId;

    /** 服务时间 */
    private LocalDateTime serviceTime;

    /** 服务内容与手法记录 */
    private String content;

    /** 顾客评分 1-5 */
    private Integer star;

    /** 顾客评价 */
    private String comment;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 顾客 */
    @TableField(exist = false)
    private String customerName;

    /** 技师 */
    @TableField(exist = false)
    private String therapistName;

    /** 项目 */
    @TableField(exist = false)
    private String itemName;

    /** 预约号 */
    @TableField(exist = false)
    private String appointNo;

    /** 评价时间 */
    @TableField(exist = false)
    private String commentTime;

}
