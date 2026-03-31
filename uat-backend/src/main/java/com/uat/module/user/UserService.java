package com.uat.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.common.util.BeanCopyUtil;
import com.uat.module.user.dto.CreateUserRequest;
import com.uat.module.user.dto.UserVO;
import com.uat.module.user.entity.User;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserVO create(CreateUserRequest request) {
        if (userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername())) != null) {
            throw new BizException("username already exists");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setEmail(request.getEmail());
        user.setSystemRole(request.getSystemRole());
        user.setStatus(1);
        userMapper.insert(user);
        return toVO(user);
    }

    public PageResult<UserVO> list(int page, int size) {
        Page<User> userPage = userMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<User>().orderByDesc(User::getId));
        Page<UserVO> voPage = Page.of(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        List<UserVO> records = userPage.getRecords().stream().map(this::toVO).toList();
        voPage.setRecords(records);
        return PageResult.of(voPage);
    }

    public void toggleStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("user not found");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    public UserVO toVO(User user) {
        return BeanCopyUtil.copy(user, UserVO.class);
    }
}
