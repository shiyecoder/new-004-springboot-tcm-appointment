package com.tcm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 疗程卡（预付次卡）
 */
@Data
@TableName("course_card")
public class CourseCard {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 卡号 */
    private String cardNo;

    /** 持卡人 */
    private Long customerId;

    /** 适用项目 */
    private Long itemId;

    /** 总次数 */
    private Integer totalTimes;

    /** 已用次数 */
    private Integer usedTimes;

    /** 购卡金额 */
    private BigDecimal amount;

    /** 到期日 */
    private LocalDate expireDate;

    /** 1 有效 2 已用完 3 已过期 4 已退卡 5 退卡审批中 */
    private Integer status;

    /** 退卡原因 */
    private String refundReason;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

    /** 持卡人 */
    @TableField(exist = false)
    private String customerName;

    /** 手机 */
    @TableField(exist = false)
    private String customerPhone;

    /** 项目名称 */
    @TableField(exist = false)
    private String itemName;

    /** 剩余次数 */
    @TableField(exist = false)
    private Integer remainTimes;

    /** 剩余天数 */
    @TableField(exist = false)
    private Long expireDays;

    /** 单次价 */
    @TableField(exist = false)
    private String itemPrice;

}
