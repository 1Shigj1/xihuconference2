package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.InteractionLog;
import cn.edu.zjut.xihuconference.mapper.InteractionLogMapper;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 互动记录Service实现类
 */
@Service
public class InteractionLogServiceImpl extends ServiceImpl<InteractionLogMapper, InteractionLog> 
        implements InteractionLogService {

    @Override
    public boolean logInteraction(Long userId, String targetType, Long targetId, String actionType) {
        // 对于LIKE类型,检查是否已存在,避免重复
        if ("LIKE".equals(actionType) && hasInteraction(userId, targetType, targetId, actionType)) {
            return true;
        }
        
        // 创建互动记录
        InteractionLog log = new InteractionLog();
        log.setUserId(userId);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setActionType(actionType);
        
        return this.save(log);
    }

    @Override
    public boolean hasInteraction(Long userId, String targetType, Long targetId, String actionType) {
        return this.lambdaQuery()
                .eq(InteractionLog::getUserId, userId)
                .eq(InteractionLog::getTargetType, targetType)
                .eq(InteractionLog::getTargetId, targetId)
                .eq(InteractionLog::getActionType, actionType)
                .exists();
    }

    @Override
    public boolean removeInteraction(Long userId, String targetType, Long targetId, String actionType) {
        return this.lambdaUpdate()
                .eq(InteractionLog::getUserId, userId)
                .eq(InteractionLog::getTargetType, targetType)
                .eq(InteractionLog::getTargetId, targetId)
                .eq(InteractionLog::getActionType, actionType)
                .remove();
    }

    @Override
    public long countByTarget(String targetType, Long targetId, String actionType) {
        return this.lambdaQuery()
                .eq(InteractionLog::getTargetType, targetType)
                .eq(InteractionLog::getTargetId, targetId)
                .eq(InteractionLog::getActionType, actionType)
                .count();
    }
    
    @Override
    public boolean toggleInteraction(Long userId, String targetType, Long targetId, String actionType) {
        // 检查是否已存在
        boolean exists = hasInteraction(userId, targetType, targetId, actionType);
        
        if (exists) {
            // 已存在,则取消
            removeInteraction(userId, targetType, targetId, actionType);
            return false;
        } else {
            // 不存在,则添加
            logInteraction(userId, targetType, targetId, actionType);
            return true;
        }
    }
    
    @Override
    public boolean recordChat(Long liveId, Long userId, String content) {
        // 记录聊天为互动类型CHAT
        InteractionLog log = new InteractionLog();
        log.setUserId(userId);
        log.setTargetType("LIVE");
        log.setTargetId(liveId);
        log.setActionType("CHAT");
        // 注意: InteractionLog表可能没有content字段，这里只记录互动行为
        // 如果需要保存聊天内容，需要单独的聊天记录表
        return this.save(log);
    }
}
