package com.uat.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.common.exception.BizException;
import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            throw new BizException(401, "invalid username or password");
        }
        return new UserPrincipal(user.getId(), user.getUsername(), user.getPassword(),
                user.getRealName(), user.getSystemRole(), user.getStatus());
    }
}
