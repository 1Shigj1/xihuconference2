package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.PointLog;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.PointLogMapper;
import cn.edu.zjut.xihuconference.service.PointLogService;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 积分流水Service实现类
 */
@Service
public class PointLogServiceImpl extends ServiceImpl<PointLogMapper, PointLog> 
        implements PointLogService {

    @Autowired
    private UserService userService;

    @Override
    @Transactional
    public boolean logPoints(Long userId, Integer changeType, Integer amount, String description) {
        // 1. 记录积分流水
        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setChangeType(changeType);
        log.setAmount(amount);
        log.setDescription(description);
        log.setCreateTime(LocalDateTime.now()); // 手动设置创建时间
        
        boolean saveSuccess = this.save(log);
        
        if (saveSuccess) {
            // 2. 更新用户积分余额
            User user = userService.getById(userId);
            if (user != null) {
                user.setPointsBalance(user.getPointsBalance() + amount);
                userService.updateById(user);
            }
        }
        
        return saveSuccess;
    }
}
