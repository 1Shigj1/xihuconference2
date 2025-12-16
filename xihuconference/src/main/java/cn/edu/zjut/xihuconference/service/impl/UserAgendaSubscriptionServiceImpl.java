package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.UserAgendaSubscription;
import cn.edu.zjut.xihuconference.mapper.UserAgendaSubscriptionMapper;
import cn.edu.zjut.xihuconference.service.UserAgendaSubscriptionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 用户议程订阅Service实现类
 */
@Service
public class UserAgendaSubscriptionServiceImpl extends ServiceImpl<UserAgendaSubscriptionMapper, UserAgendaSubscription> 
        implements UserAgendaSubscriptionService {

    @Override
    public boolean subscribe(Long userId, Long agendaId) {
        // 检查是否已订阅
        boolean exists = this.lambdaQuery()
                .eq(UserAgendaSubscription::getUserId, userId)
                .eq(UserAgendaSubscription::getAgendaId, agendaId)
                .exists();
        
        if (exists) {
            return true; // 已订阅
        }
        
        // 创建订阅记录
        UserAgendaSubscription subscription = new UserAgendaSubscription();
        subscription.setUserId(userId);
        subscription.setAgendaId(agendaId);
        
        return this.save(subscription);
    }

    @Override
    public boolean unsubscribe(Long userId, Long agendaId) {
        System.out.println("执行 unsubscribe 方法: userId=" + userId + ", agendaId=" + agendaId);
        
        // 先查询是否存在订阅记录
        long count = this.lambdaQuery()
                .eq(UserAgendaSubscription::getUserId, userId)
                .eq(UserAgendaSubscription::getAgendaId, agendaId)
                .count();
        
        System.out.println("找到订阅记录数量: " + count);
        
        if (count == 0) {
            System.out.println("没有找到订阅记录，返回false");
            return false;
        }
        
        boolean result = this.lambdaUpdate()
                .eq(UserAgendaSubscription::getUserId, userId)
                .eq(UserAgendaSubscription::getAgendaId, agendaId)
                .remove();
        
        System.out.println("删除订阅记录结果: " + result);
        return result;
    }
}
