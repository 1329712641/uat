package com.uat.module.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
