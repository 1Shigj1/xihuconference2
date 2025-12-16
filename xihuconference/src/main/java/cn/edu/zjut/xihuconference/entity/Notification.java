package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 互动消息通知实体
 */
@Data
@TableName("notification")
public class Notification {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 接收通知的用户ID
     */
    private Long userId;
    
    /**
     * 触发通知的用户ID（点赞者/评论者）
     */
    private Long fromUserId;
    
    /**
     * 通知类型：POST_LIKE(帖子点赞), COMMENT_LIKE(评论点赞), POST_COMMENT(帖子评论), COMMENT_REPLY(评论回复)
     */
    private String type;
    
    /**
     * 关联的帖子ID
     */
    private Long postId;
    
    /**
     * 目标类型（POST/ACTIVITY，用于区分跳转）
     */
    private String targetType;
    
    /**
     * 目标ID（帖子ID或活动ID）
     */
    private Long targetId;
    
    /**
     * 关联的评论ID（如果是评论相关）
     */
    private Long commentId;
    
    /**
     * 评论内容（用于显示）
     */
    private String content;
    
    /**
     * 是否已读：0未读，1已读
     */
    private Integer isRead;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
