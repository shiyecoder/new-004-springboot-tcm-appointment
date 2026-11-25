package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.SysNotice;
import org.apache.ibatis.annotations.Mapper;

/** sys_notice 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
}
