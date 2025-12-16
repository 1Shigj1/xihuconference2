package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Notification;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
 * 消息通知服务接口
 */
public interface NotificationService extends IService<Notification> {
    
    /**
     * 创建点赞帖子通知
     */
    void createPostLikeNotification(Long postId, Long fromUserId);
    
    /**
     * 创建点赞评论通知
     */
    void createCommentLikeNotification(Long commentId, Long fromUserId);
    
    /**
     * 创建帖子评论通知
     */
    void createPostCommentNotification(Long postId, Long commentId, Long fromUserId, String content);
    
    /**
     * 创建评论回复通知
     */
    void createCommentReplyNotification(Long commentId, Long replyId, Long fromUserId, String content);
    
    /**
     * 创建活动评论通知
     */
    void createActivityCommentNotification(Long activityId, Long commentId, Long fromUserId, String content);
    
    /**
     * 创建活动评论回复通知
     */
    void createActivityCommentReplyNotification(Long commentId, Long replyId, Long fromUserId, String content);
    
    /**
     * 获取用户的通知列表（带详细信息）
     */
    List<Map<String, Object>> getUserNotifications(Long userId, Integer page, Integer pageSize);
    
    /**
     * 获取未读通知数量
     */
    Long getUnreadCount(Long userId);
    
    /**
     * 标记为已读
     */
    void markAsRead(Long notificationId, Long userId);
    
    /**
     * 标记全部为已读
     */
    void markAllAsRead(Long userId);
}
