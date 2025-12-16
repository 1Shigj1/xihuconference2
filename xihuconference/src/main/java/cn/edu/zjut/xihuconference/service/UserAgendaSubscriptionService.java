package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.UserAgendaSubscription;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 用户议程订阅Service接口
 */
public interface UserAgendaSubscriptionService extends IService<UserAgendaSubscription> {
    
    /**
     * 订阅议程
     * @param userId 用户ID
     * @param agendaId 议程ID
     * @return 是否成功
     */
    boolean subscribe(Long userId, Long agendaId);
    
    /**
     * 取消订阅
     * @param userId 用户ID
     * @param agendaId 议程ID
     * @return 是否成功
     */
    boolean unsubscribe(Long userId, Long agendaId);
}
