package com.tcm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tcm.entity.CourseCard;
import org.apache.ibatis.annotations.Mapper;

/** course_card 数据访问，单表 CRUD 由 MyBatis-Plus 提供 */
@Mapper
public interface CourseCardMapper extends BaseMapper<CourseCard> {
}
