package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.User;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 用户Service接口
 */
public interface UserService extends IService<User> {
    
    /**
     * 分页查询用户列表
     */
    Page<User> pageList(Long current, Long size, String nickname, String phone);
    
    /**
     * 根据openid查询用户
     */
    User getByOpenid(String openid);
}
