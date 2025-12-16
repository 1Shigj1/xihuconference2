package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.*;
import cn.edu.zjut.xihuconference.mapper.*;
import cn.edu.zjut.xihuconference.service.NotificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息通知服务实现
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {
    
    @Autowired
    private PostMapper postMapper;
    
    @Autowired
    private CommentMapper commentMapper;
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private ActivityMapper activityMapper;
    
    @Override
    public void createPostLikeNotification(Long postId, Long fromUserId) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getUserId().equals(fromUserId)) {
            return; // 不给自己发通知
        }
        
        Notification notification = new Notification();
        notification.setUserId(post.getUserId());
        notification.setFromUserId(fromUserId);
        notification.setType("POST_LIKE");
        notification.setPostId(postId);
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        
        this.save(notification);
    }
    
    @Override
    public void createCommentLikeNotification(Long commentId, Long fromUserId) {
        System.out.println("=== NotificationServiceImpl.createCommentLikeNotification 被调用 ===");
        System.out.println("CommentId: " + commentId);
        System.out.println("FromUserId: " + fromUserId);
        
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            System.err.println("评论不存在: " + commentId);
            return;
        }
        
        if (comment.getUserId().equals(fromUserId)) {
            System.out.println("不给自己发通知");
            return;
        }
        
        System.out.println("评论作者: " + comment.getUserId());
        System.out.println("评论目标类型: " + comment.getTargetType());
        System.out.println("评论目标ID: " + comment.getTargetId());
        
        Notification notification = new Notification();
        notification.setUserId(comment.getUserId());
        notification.setFromUserId(fromUserId);
        notification.setType("COMMENT_LIKE");
        
        // 根据评论类型设置目标信息
        if ("ACTIVITY".equals(comment.getTargetType())) {
            notification.setTargetType("ACTIVITY");
            notification.setTargetId(comment.getTargetId());
            System.out.println("活动评论点赞通知");
        } else {
            notification.setPostId(comment.getTargetId());
            notification.setTargetType("POST");
            notification.setTargetId(comment.getTargetId());
            System.out.println("帖子评论点赞通知");
        }
        
        notification.setCommentId(commentId);
        notification.setContent(comment.getContent());
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        
        System.out.println("准备保存点赞通知到数据库...");
        this.save(notification);
        System.out.println("点赞通知保存成功，ID: " + notification.getId());
    }
    
    @Override
    public void createPostCommentNotification(Long postId, Long commentId, Long fromUserId, String content) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getUserId().equals(fromUserId)) {
            return;
        }
        
        Notification notification = new Notification();
        notification.setUserId(post.getUserId());
        notification.setFromUserId(fromUserId);
        notification.setType("POST_COMMENT");
        notification.setPostId(postId);
        notification.setCommentId(commentId);
        notification.setContent(content);
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        
        this.save(notification);
    }
    
    @Override
    public void createCommentReplyNotification(Long commentId, Long replyId, Long fromUserId, String content) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getUserId().equals(fromUserId)) {
            return;
        }
        
        Notification notification = new Notification();
        notification.setUserId(comment.getUserId());
        notification.setFromUserId(fromUserId);
        notification.setType("COMMENT_REPLY");
        notification.setPostId(comment.getTargetId()); // Comment使用targetId
        notification.setCommentId(replyId);
        notification.setContent(content);
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        
        this.save(notification);
    }
    
    @Override
    public void createActivityCommentNotification(Long activityId, Long commentId, Long fromUserId, String content) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            return; // 活动不存在
        }
        
        // 活动评论通知发给活动创建者（如果有userId字段）或系统管理员
        // 由于Activity表没有userId字段，这里暂不发通知
        // 可以后续扩展Activity表添加organizerId字段
    }
    
    @Override
    public void createActivityCommentReplyNotification(Long commentId, Long replyId, Long fromUserId, String content) {
        try {
            System.out.println("=== NotificationServiceImpl.createActivityCommentReplyNotification 被调用 ===");
            System.out.println("CommentId: " + commentId);
            System.out.println("ReplyId: " + replyId);
            System.out.println("FromUserId: " + fromUserId);
            
            if (commentId == null || replyId == null || fromUserId == null) {
                System.err.println("参数为null，无法创建通知");
                return;
            }
            
            Comment comment = commentMapper.selectById(commentId);
            if (comment == null) {
                System.err.println("评论不存在: " + commentId);
                return;
            }
            
            System.out.println("找到被回复的评论，用户ID: " + comment.getUserId());
            System.out.println("评论目标类型: " + comment.getTargetType());
            System.out.println("评论目标ID: " + comment.getTargetId());
            
            if (comment.getUserId().equals(fromUserId)) {
                System.out.println("不给自己发通知");
                return;
            }
            
            // 检查是否为活动评论
            if (!"ACTIVITY".equals(comment.getTargetType())) {
                System.err.println("不是活动评论，跳过: " + comment.getTargetType());
                return;
            }
            
            Notification notification = new Notification();
            notification.setUserId(comment.getUserId());
            notification.setFromUserId(fromUserId);
            notification.setType("COMMENT_REPLY");
            notification.setTargetType("ACTIVITY");
            notification.setTargetId(comment.getTargetId()); // 活动ID
            notification.setCommentId(replyId);
            notification.setContent(content);
            notification.setIsRead(0);
            notification.setCreateTime(LocalDateTime.now());
            
            System.out.println("准备保存通知到数据库...");
            System.out.println("通知详情: userId=" + notification.getUserId() + 
                             ", fromUserId=" + notification.getFromUserId() + 
                             ", type=" + notification.getType() +
                             ", targetType=" + notification.getTargetType() +
                             ", targetId=" + notification.getTargetId() +
                             ", commentId=" + notification.getCommentId());
            
            boolean result = this.save(notification);
            System.out.println("通知保存结果: " + result + ", ID: " + notification.getId());
        } catch (Exception e) {
            System.err.println("=== 创建活动评论回复通知时发生异常 ===");
            e.printStackTrace();
            throw e; // 重新抛出异常以便外层捕获
        }
    }
    
    @Override
    public List<Map<String, Object>> getUserNotifications(Long userId, Integer page, Integer pageSize) {
        int offset = (page - 1) * pageSize;
        
        List<Notification> notifications = this.lambdaQuery()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreateTime)
                .last("LIMIT " + offset + "," + pageSize)
                .list();
        
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Notification notification : notifications) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", notification.getId());
            map.put("type", notification.getType());
            map.put("postId", notification.getPostId());
            map.put("targetType", notification.getTargetType());
            map.put("targetId", notification.getTargetId());
            map.put("commentId", notification.getCommentId());
            map.put("content", notification.getContent());
            map.put("isRead", notification.getIsRead());
            map.put("createTime", notification.getCreateTime());
            
            // 获取触发用户信息
            User fromUser = userMapper.selectById(notification.getFromUserId());
            if (fromUser != null) {
                Map<String, Object> fromUserInfo = new HashMap<>();
                fromUserInfo.put("id", fromUser.getId());
                fromUserInfo.put("nickname", fromUser.getNickname());
                fromUserInfo.put("avatar", fromUser.getAvatarUrl()); // User使用avatarUrl
                map.put("fromUser", fromUserInfo);
            }
            
            // 获取帖子信息
            if (notification.getPostId() != null) {
                Post post = postMapper.selectById(notification.getPostId());
                if (post != null) {
                    Map<String, Object> postInfo = new HashMap<>();
                    postInfo.put("id", post.getId());
                    postInfo.put("content", post.getContent());
                    map.put("post", postInfo);
                }
            }
            
            result.add(map);
        }
        
        return result;
    }
    
    @Override
    public Long getUnreadCount(Long userId) {
        return this.lambdaQuery()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .count();
    }
    
    @Override
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = this.getById(notificationId);
        if (notification != null && notification.getUserId().equals(userId)) {
            notification.setIsRead(1);
            this.updateById(notification);
        }
    }
    
    @Override
    public void markAllAsRead(Long userId) {
        this.lambdaUpdate()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1)
                .update();
    }
}
