package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.UserMapper;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 用户Service实现
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    
    @Override
    public Page<User> pageList(Long current, Long size, String nickname, String phone) {
        Page<User> page = new Page<>(current, size);
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        
        if (nickname != null && !nickname.isEmpty()) {
            queryWrapper.like(User::getNickname, nickname);
        }
        if (phone != null && !phone.isEmpty()) {
            queryWrapper.like(User::getPhone, phone);
        }
        
        queryWrapper.orderByDesc(User::getCreateTime);
        return this.page(page, queryWrapper);
    }
    
    @Override
    public User getByOpenid(String openid) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getOpenid, openid);
        return this.getOne(queryWrapper);
    }
}
