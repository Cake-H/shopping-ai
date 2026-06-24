package com.course.shoppingai.mapper;

import com.course.shoppingai.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    SysUser findByUsername(@Param("username") String username);

    int countUsers();

    int insert(SysUser user);
}
