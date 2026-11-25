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
 * 技师档案
 */
@Data
@TableName("therapist")
public class Therapist {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联账号 */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 资格证书编号 */
    private String certNo;

    /** 擅长项目 ID 列表 */
    private String skills;

    /** 星级 */
    private BigDecimal star;

    /** 头像 */
    private String avatar;

    /** 简介 */
    private String intro;

    /** 1 在职 0 离职 */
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

    /** 擅长项目名称（展示用） */
    @TableField(exist = false)
    private String skillNames;

    /** 在售项目数（展示用） */
    @TableField(exist = false)
    private Integer itemCount;

}
