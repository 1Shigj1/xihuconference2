package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.PointLog;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.PointLogMapper;
import cn.edu.zjut.xihuconference.mapper.UserMapper;
import cn.edu.zjut.xihuconference.service.PointService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 积分服务实现
 */
@Service
public class PointServiceImpl extends ServiceImpl<PointLogMapper, PointLog> implements PointService {

    @Autowired
    private UserMapper userMapper;

    @Transactional
    @Override
    public boolean addPoints(Long userId, Integer changeType, Integer amount, String description) {
        // 更新用户积分余额
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        
        user.setPointsBalance(user.getPointsBalance() + amount);
        userMapper.updateById(user);
        
        // 记录积分流水
        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setChangeType(changeType);
        log.setAmount(amount);
        log.setDescription(description);
        
        return save(log);
    }

    @Transactional
    @Override
    public boolean deductPoints(Long userId, Integer amount, String description) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getPointsBalance() < amount) {
            return false;
        }
        
        user.setPointsBalance(user.getPointsBalance() - amount);
        userMapper.updateById(user);
        
        // 记录积分流水（负数）
        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setChangeType(2); // 抽奖扣除
        log.setAmount(-amount);
        log.setDescription(description);
        
        return save(log);
    }

    @Override
    public Integer getUserPoints(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null ? user.getPointsBalance() : 0;
    }

    @Override
    public Page<PointLog> getUserPointLogs(Long userId, Long current, Long size) {
        Page<PointLog> page = new Page<>(current, size);
        return lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .orderByDesc(PointLog::getCreateTime)
                .page(page);
    }

    @Transactional
    @Override
    public boolean dailyCheckIn(Long userId) {
        // 检查今天是否已签到
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);
        
        long count = lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .eq(PointLog::getChangeType, 1) // 签到类型
                .ge(PointLog::getCreateTime, todayStart)
                .lt(PointLog::getCreateTime, todayEnd)
                .count();
        
        if (count > 0) {
            return false; // 今天已签到
        }
        
        // 签到奖励10积分
        return addPoints(userId, 1, 10, "每日签到");
    }
}
