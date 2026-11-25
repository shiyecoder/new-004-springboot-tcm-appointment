package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.TherapyItem;
import org.apache.ibatis.annotations.Mapper;

/** therapy_item 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface TherapyItemMapper extends BaseMapper<TherapyItem> {
}
