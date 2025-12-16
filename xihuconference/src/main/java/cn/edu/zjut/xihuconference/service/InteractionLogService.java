package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.InteractionLog;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 互动记录Service接口
 */
public interface InteractionLogService extends IService<InteractionLog> {
    
    /**
     * 记录互动
     * @param userId 用户ID
     * @param targetType 目标类型(NEWS/POST/ACTIVITY/MATERIAL)
     * @param targetId 目标ID
     * @param actionType 动作类型(LIKE/SHARE/DOWNLOAD/VIEW)
     * @return 是否成功
     */
    boolean logInteraction(Long userId, String targetType, Long targetId, String actionType);
    
    /**
     * 检查是否已有互动记录
     * @param userId 用户ID
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @param actionType 动作类型
     * @return 是否存在
     */
    boolean hasInteraction(Long userId, String targetType, Long targetId, String actionType);
    
    /**
     * 取消互动
     * @param userId 用户ID
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @param actionType 动作类型
     * @return 是否成功
     */
    boolean removeInteraction(Long userId, String targetType, Long targetId, String actionType);
    
    /**
     * 统计互动数量
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @param actionType 动作类型
     * @return 数量
     */
    long countByTarget(String targetType, Long targetId, String actionType);
    
    /**
     * 切换互动状态(有则取消,无则添加)
     * @param userId 用户ID
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @param actionType 动作类型
     * @return 切换后的状态(true=已互动, false=已取消)
     */
    boolean toggleInteraction(Long userId, String targetType, Long targetId, String actionType);
    
    /**
     * 记录直播聊天消息
     * @param liveId 直播ID
     * @param userId 用户ID
     * @param content 聊天内容
     * @return 是否成功
     */
    boolean recordChat(Long liveId, Long userId, String content);
}
