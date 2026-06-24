package com.course.shoppingai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QueryMapper {
    List<Map<String, Object>> executeSelect(@Param("sql") String sql);
}
