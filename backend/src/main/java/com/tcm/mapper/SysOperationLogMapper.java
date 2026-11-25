package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/** sys_operation_log 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
