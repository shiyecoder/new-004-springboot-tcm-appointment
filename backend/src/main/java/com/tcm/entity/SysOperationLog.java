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
 * AOP 操作日志
 */
@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人 */
    private Long operatorId;

    /** 模块名 */
    private String module;

    /** 操作描述 */
    private String action;

    /** 请求地址 */
    private String requestUri;

    /** 请求方法 */
    private String requestMethod;

    /** 入参快照 */
    private String params;

    /** 客户端 IP */
    private String ip;

    /** 耗时毫秒 */
    private Integer costMs;

    /** 发生时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 操作人 */
    @TableField(exist = false)
    private String operatorName;

}
