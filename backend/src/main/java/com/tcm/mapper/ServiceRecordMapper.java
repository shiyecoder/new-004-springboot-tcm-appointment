package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.ServiceRecord;
import org.apache.ibatis.annotations.Mapper;

/** service_record 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface ServiceRecordMapper extends BaseMapper<ServiceRecord> {
}
