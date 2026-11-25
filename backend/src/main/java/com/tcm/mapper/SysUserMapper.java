package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/** sys_user 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
