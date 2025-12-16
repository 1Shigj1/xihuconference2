package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Comment;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.service.CommentService;
import cn.edu.zjut.xihuconference.service.NotificationService;
import cn.edu.zjut.xihuconference.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 评论Controller
 * 提供评论的增删查功能
 */
@RestController
@RequestMapping("/api/comments")
@CrossOrigin
public class CommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserService userService;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;  // 添加WebSocket消息模板
    
    @Autowired
    private NotificationService notificationService;  // 添加通知服务

    /**
     * 获取评论列表
     * @param targetType 目标类型(POST/ACTIVITY/LIVE)
     * @param targetId 目标ID
     */
    @GetMapping("/list")
    public Result<List<Comment>> getCommentList(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        
        List<Comment> comments = commentService.getComments(targetType, targetId);
        return Result.success(comments);
    }

    /**
     * 统计评论数量
     * @param targetType 目标类型
     * @param targetId 目标ID
     */
    @GetMapping("/count")
    public Result<Long> getCommentCount(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        
        long count = commentService.countByTarget(targetType, targetId);
        return Result.success(count);
    }

    /**
     * 发表评论 (REST API方式，非WebSocket)
     */
    @PostMapping("/add")
    public Result<Comment> addComment(@RequestBody Comment comment) {
        System.out.println("========== /api/comments/add 接口被调用 ==========");
        System.out.println("UserId: " + comment.getUserId());
        System.out.println("TargetType: " + comment.getTargetType());
        System.out.println("TargetId: " + comment.getTargetId());
        System.out.println("Content: " + comment.getContent());
        System.out.println("ParentId: " + comment.getParentId());
        
        if (comment.getUserId() == null || comment.getTargetType() == null 
                || comment.getTargetId() == null || comment.getContent() == null) {
            return Result.error("参数不完整");
        }
        
        boolean success = commentService.save(comment);
        
        System.out.println("=== 评论保存结果 ===");
        System.out.println("保存成功: " + success);
        System.out.println("评论ID: " + comment.getId());
        
        if (success) {
            // 填充用户信息
            User user = userService.getById(comment.getUserId());
            if (user != null) {
                comment.setUserNickname(user.getNickname());
                comment.setUserAvatar(user.getAvatarUrl());
            }

            // 填充回复目标信息
            if (comment.getParentId() != null && comment.getParentId() != 0) {
                Comment parent = commentService.getById(comment.getParentId());
                if (parent != null) {
                    User parentUser = userService.getById(parent.getUserId());
                    if (parentUser != null) {
                        comment.setReplyToUser(parentUser.getNickname());
                    }
                }
            }
            
            // 如果是直播评论，通过WebSocket广播
            if ("LIVE".equals(comment.getTargetType())) {
                messagingTemplate.convertAndSend(
                    "/topic/live/" + comment.getTargetId() + "/comment", 
                    comment
                );
            }
            
            // 创建通知（仅在回复别人的评论时，不包括直接评论活动本身）
            if (comment.getParentId() != null && comment.getParentId() > 0) {
                System.out.println(">>> 检测到这是一条回复评论，准备创建通知");
                
                if (comment.getId() == null) {
                    System.err.println("!!! 错误：评论ID为null，无法创建通知");
                } else {
                    try {
                        // 根据目标类型创建不同的通知
                        if ("ACTIVITY".equals(comment.getTargetType())) {
                            System.out.println(">>> 调用 createActivityCommentReplyNotification");
                            notificationService.createActivityCommentReplyNotification(
                                comment.getParentId(), 
                                comment.getId(), 
                                comment.getUserId(), 
                                comment.getContent()
                            );
                        } else if ("POST".equals(comment.getTargetType())) {
                            System.out.println(">>> 调用 createCommentReplyNotification (社区)");
                            notificationService.createCommentReplyNotification(
                                comment.getParentId(), 
                                comment.getId(), 
                                comment.getUserId(), 
                                comment.getContent()
                            );
                        }
                        System.out.println(">>> 通知创建完成");
                    } catch (Exception e) {
                        System.err.println("!!! 创建通知时发生异常:");
                        e.printStackTrace();
                    }
                }
            } else {
                System.out.println(">>> 这是直接评论，不创建通知");
            }
            
            System.out.println("========== /api/comments/add 接口处理完成 ==========");
            return Result.success(comment);
        }
        return Result.error("发表失败");
    }

    /**
     * 删除评论（需要验证是否为评论作者，级联删除所有回复）
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteComment(@PathVariable Long id, @RequestParam Long userId) {
        // 验证评论是否存在
        Comment comment = commentService.getById(id);
        if (comment == null) {
            return Result.error("评论不存在");
        }
        
        // 验证是否为评论作者
        if (!comment.getUserId().equals(userId)) {
            return Result.error("只能删除自己的评论");
        }
        
        // 级联删除评论及其所有回复
        boolean success = commentService.deleteCommentWithReplies(id);
        
        if (success) {
            System.out.println("===== 删除评论成功，评论ID: " + id + "，级联删除所有回复 =====");
            return Result.success("删除成功");
        }
        
        return Result.error("删除失败");
    }

    /**
     * 获取直播间聊天记录（分页）
     */
    @GetMapping("/live/{liveId}")
    public Result<List<Comment>> getLiveComments(
            @PathVariable Long liveId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "50") Integer pageSize) {
        
        List<Comment> comments = commentService.lambdaQuery()
                .eq(Comment::getTargetType, "LIVE")
                .eq(Comment::getTargetId, liveId)
                .orderByDesc(Comment::getCreateTime)
                .last("LIMIT " + (pageNum - 1) * pageSize + ", " + pageSize)
                .list();
        
        // 填充用户信息和回复目标信息
        for (Comment comment : comments) {
            // 填充评论者信息
            User user = userService.getById(comment.getUserId());
            if (user != null) {
                comment.setUserNickname(user.getNickname());
                comment.setUserAvatar(user.getAvatarUrl());
            }
            
            // 填充回复目标信息
            if (comment.getParentId() != null && comment.getParentId() != 0) {
                Comment parent = commentService.getById(comment.getParentId());
                if (parent != null) {
                    User parentUser = userService.getById(parent.getUserId());
                    if (parentUser != null) {
                        comment.setReplyToUser(parentUser.getNickname());
                    }
                }
            }
        }
        
        return Result.success(comments);
    }
}
