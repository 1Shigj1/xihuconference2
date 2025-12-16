package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.dto.CommentRequest;
import cn.edu.zjut.xihuconference.dto.InteractionRequest;
import cn.edu.zjut.xihuconference.dto.PublishPostRequest;
import cn.edu.zjut.xihuconference.entity.Comment;
import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.entity.Topic;
import cn.edu.zjut.xihuconference.service.CommentService;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import cn.edu.zjut.xihuconference.service.PostService;
import cn.edu.zjut.xihuconference.service.TopicService;
import cn.edu.zjut.xihuconference.vo.PostFeedVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 社区Controller
 */
@RestController
@RequestMapping("/api/community")
@CrossOrigin
public class CommunityController {

    @Autowired
    private PostService postService;
    
    @Autowired
    private TopicService topicService;
    
    @Autowired
    private InteractionLogService interactionLogService;
    
    @Autowired
    private CommentService commentService;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.ContentAuditService contentAuditService;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.NotificationService notificationService;

    /**
     * 获取帖子Feed流
     */
    @GetMapping("/feed")
    public Result<Page<PostFeedVO>> getFeed(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam Long conferenceId,
            @RequestParam(required = false) Long topicId,
            @RequestParam(required = false) Long userId) {
        
        Page<PostFeedVO> feed = postService.getFeed(current, size, conferenceId, topicId, userId);
        return Result.success(feed);
    }

    /**
     * 获取帖子详情
     */
    @GetMapping("/post/{id}")
    public Result<PostFeedVO> getPostDetail(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        System.out.println("===== 调用getPostDetail接口，帖子ID: " + id + " =====");
        PostFeedVO post = postService.getPostDetail(id, userId);
        if (post == null) {
            return Result.error("帖子不存在");
        }
        
        // 增加帖子中所有话题的热度（点击1次帖子，所有相关话题+1）
        incrementTopicsHeat(post.getContent(), post.getConferenceId());
        
        return Result.success(post);
    }

    /**
     * 发布帖子
     */
    @PostMapping("/publish")
    public Result<String> publishPost(@RequestBody PublishPostRequest request) {
        if (request.getUserId() == null || request.getConferenceId() == null) {
            return Result.error("参数错误");
        }
        
        if (request.getContent() == null || request.getContent().isEmpty()) {
            return Result.error("内容不能为空");
        }
        
        // 内容审核：检查标题和内容是否包含违禁词
        cn.edu.zjut.xihuconference.dto.ContentAuditResult auditResult = 
            contentAuditService.auditMultipleContent(request.getTitle(), request.getContent());
        if (!auditResult.getPassed()) {
            return Result.error("发布失败：" + auditResult.getReason());
        }
        
        // 解析帖子中的话题
        Set<String> topics = topicService.parseTopics(request.getContent());
        List<Long> topicIds = new java.util.ArrayList<>();
        
        // 创建或获取话题
        for (String topicTitle : topics) {
            Long topicId = topicService.getOrCreateTopic(topicTitle, request.getConferenceId());
            topicIds.add(topicId);
        }
        
        Post post = new Post();
        post.setUserId(request.getUserId());
        post.setConferenceId(request.getConferenceId());
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        
        // 将图片列表转为逗号分隔字符串
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            post.setImages(String.join(",", request.getImages()));
        }
        
        // 如果有话题，设置第一个话题为主话题
        if (!topicIds.isEmpty()) {
            post.setTopicId(topicIds.get(0));
        } else if (request.getTopicId() != null) {
            post.setTopicId(request.getTopicId());
        }
        
        post.setIsRepost(false);
        
        boolean success = postService.save(post);
        return success ? Result.success("发布成功") : Result.error("发布失败");
    }

    /**
     * 转发内容到社区（支持转发帖子）
     */
    @PostMapping("/repost")
    public Result<String> repostContent(@RequestBody PublishPostRequest request) {
        if (request.getUserId() == null || request.getConferenceId() == null 
                || request.getRefType() == null || request.getRefId() == null) {
            return Result.error("参数错误");
        }
        
        // 内容审核：检查转发评论是否包含违禁词
        if (request.getContent() != null && !request.getContent().isEmpty()) {
            cn.edu.zjut.xihuconference.dto.ContentAuditResult auditResult = 
                contentAuditService.auditMultipleContent(request.getTitle(), request.getContent());
            if (!auditResult.getPassed()) {
                return Result.error("转发失败：" + auditResult.getReason());
            }
        }
        
        // 解析转发内容中的话题
        Set<String> topics = topicService.parseTopics(request.getContent());
        List<Long> topicIds = new java.util.ArrayList<>();
        
        // 创建或获取话题
        for (String topicTitle : topics) {
            Long topicId = topicService.getOrCreateTopic(topicTitle, request.getConferenceId());
            topicIds.add(topicId);
        }
        
        Post post = new Post();
        post.setUserId(request.getUserId());
        post.setConferenceId(request.getConferenceId());
        post.setContent(request.getContent()); // 转发时的推荐语
        post.setTitle(request.getTitle()); // 转发标题
        
        // 转发时也可以添加图片
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            post.setImages(String.join(",", request.getImages()));
        }
        
        // 如果有话题，设置第一个话题为主话题
        if (!topicIds.isEmpty()) {
            post.setTopicId(topicIds.get(0));
        } else if (request.getTopicId() != null) {
            post.setTopicId(request.getTopicId());
        }
        
        post.setIsRepost(true);
        post.setRefType(request.getRefType());
        post.setRefId(request.getRefId());
        
        boolean success = postService.save(post);
        return success ? Result.success("转发成功") : Result.error("转发失败");
    }

    /**
     * 点赞/取消点赞帖子或评论
     */
    @PostMapping("/like")
    public Result<String> likePost(@RequestBody InteractionRequest request) {
        if (request.getUserId() == null || request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        // 如果没有指定类型，默认为帖子
        String targetType = request.getTargetType() != null ? request.getTargetType() : "POST";
        
        boolean hasLiked = interactionLogService.hasInteraction(
                request.getUserId(), targetType, request.getTargetId(), "LIKE");
        
        boolean success;
        String message;
        
        if (hasLiked) {
            success = interactionLogService.removeInteraction(
                    request.getUserId(), targetType, request.getTargetId(), "LIKE");
            message = success ? "取消点赞成功" : "操作失败";
        } else {
            success = interactionLogService.logInteraction(
                    request.getUserId(), targetType, request.getTargetId(), "LIKE");
            message = success ? "点赞成功" : "操作失败";
            
            // 触发点赞通知
            if (success) {
                try {
                    if ("POST".equals(targetType)) {
                        // 帖子点赞通知
                        notificationService.createPostLikeNotification(request.getTargetId(), request.getUserId());
                    } else if ("COMMENT".equals(targetType)) {
                        // 评论点赞通知
                        notificationService.createCommentLikeNotification(request.getTargetId(), request.getUserId());
                    }
                } catch (Exception e) {
                    // 通知失败不影响主业务
                    System.err.println("创建点赞通知失败: " + e.getMessage());
                }
            }
        }
        
        return success ? Result.success(message) : Result.error(message);
    }

    /**
     * 评论帖子
     */
    @PostMapping("/comment")
    public Result<String> commentPost(@RequestBody CommentRequest request) {
        if (request.getUserId() == null || request.getTargetId() == null 
                || request.getContent() == null || request.getContent().isEmpty()) {
            return Result.error("参数错误");
        }
        
        // 内容审核：检查评论内容是否包含违禁词
        cn.edu.zjut.xihuconference.dto.ContentAuditResult auditResult = 
            contentAuditService.auditContent(request.getContent());
        if (!auditResult.getPassed()) {
            return Result.error("评论失败：" + auditResult.getReason());
        }
        
        Comment comment = new Comment();
        comment.setUserId(request.getUserId());
        comment.setTargetType("POST");
        comment.setTargetId(request.getTargetId());
        comment.setContent(request.getContent());
        comment.setParentId(request.getParentId());
        
        boolean success = commentService.save(comment);
        
        if (success) {
            // 触发评论通知
            try {
                if (request.getParentId() == null || request.getParentId() == 0) {
                    // 对帖子的评论
                    notificationService.createPostCommentNotification(
                        request.getTargetId(), comment.getId(), request.getUserId(), request.getContent());
                } else {
                    // 对评论的回复
                    notificationService.createCommentReplyNotification(
                        request.getParentId(), comment.getId(), request.getUserId(), request.getContent());
                }
            } catch (Exception e) {
                // 通知失败不影响主业务
            }
            
            // 增加帖子中所有话题的热度（评论1次帖子，所有相关话题+1）
            Post post = postService.getById(request.getTargetId());
            if (post != null && post.getContent() != null) {
                System.out.println("===== [评论] 增加话题热度，帖子ID: " + request.getTargetId() + " =====");
                incrementTopicsHeat(post.getContent(), post.getConferenceId());
            }
        }
        
        return success ? Result.success("评论成功") : Result.error("评论失败");
    }

    /**
     * 获取热门话题
     */
    @GetMapping("/topics/hot")
    public Result<List<Topic>> getHotTopics(
            @RequestParam Long conferenceId,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Topic> topics = topicService.getHotTopics(conferenceId, limit);
        return Result.success(topics);
    }
    
    /**
     * 增加话题热度（浏览帖子时调用）
     */
    @PostMapping("/topics/view")
    public Result<String> viewTopics(@RequestBody List<Long> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return Result.error("参数错误");
        }
        
        topicService.incrementViewCountBatch(topicIds);
        return Result.success("成功");
    }

    /**
     * 获取评论列表
     */
    @GetMapping("/comments/{postId}")
    public Result<List<Comment>> getComments(
            @PathVariable Long postId, 
            @RequestParam(required = false) Long userId) {
        List<Comment> comments = commentService.getComments("POST", postId);
        
        // 如果提供了userId，查询每个评论的点赞状态和点赞数
        if (userId != null && comments != null) {
            for (Comment comment : comments) {
                // 查询点赞数
                long likeCount = interactionLogService.countByTarget(
                    "COMMENT", comment.getId(), "LIKE");
                comment.setLikes((int) likeCount);
                
                // 查询当前用户是否点赞
                boolean isLiked = interactionLogService.hasInteraction(
                    userId, "COMMENT", comment.getId(), "LIKE");
                comment.setIsLiked(isLiked);
                
                // 递归处理回复
                if (comment.getReplies() != null) {
                    for (Comment reply : comment.getReplies()) {
                        long replyLikeCount = interactionLogService.countByTarget(
                            "COMMENT", reply.getId(), "LIKE");
                        reply.setLikes((int) replyLikeCount);
                        
                        boolean replyIsLiked = interactionLogService.hasInteraction(
                            userId, "COMMENT", reply.getId(), "LIKE");
                        reply.setIsLiked(replyIsLiked);
                    }
                }
            }
        }
        
        return Result.success(comments);
    }

    /**
     * 获取热门话题列表
     */
    @GetMapping("/topics")
    public Result<List<Topic>> getHotTopics(@RequestParam Long conferenceId) {
        List<Topic> topics = topicService.lambdaQuery()
                .eq(Topic::getConferenceId, conferenceId)
                .orderByDesc(Topic::getViewCount)
                .last("LIMIT 10")
                .list();
        return Result.success(topics);
    }

    /**
     * 获取用户的帖子列表
     */
    @GetMapping("/user/{userId}/posts")
    public Result<List<PostFeedVO>> getUserPosts(@PathVariable Long userId) {
        System.out.println("===== 获取用户帖子，用户ID: " + userId + " =====");
        List<PostFeedVO> posts = postService.getUserPosts(userId);
        return Result.success(posts);
    }

    /**
     * 删除帖子（需要验证是否为帖子作者）
     */
    @DeleteMapping("/post/{id}")
    public Result<String> deletePost(@PathVariable Long id, @RequestParam Long userId) {
        System.out.println("===== 删除帖子，帖子ID: " + id + ", 用户ID: " + userId + " =====");
        
        // 验证帖子是否存在
        Post post = postService.getById(id);
        if (post == null) {
            return Result.error("帖子不存在");
        }
        
        // 验证是否为帖子作者
        if (!post.getUserId().equals(userId)) {
            return Result.error("只能删除自己的帖子");
        }
        
        // 删除帖子
        boolean success = postService.removeById(id);
        if (success) {
            System.out.println("===== 帖子删除成功 =====");
            return Result.success("删除成功");
        }
        
        return Result.error("删除失败");
    }

    /**
     * 解析帖子内容中的所有话题并增加热度
     */
    private void incrementTopicsHeat(String content, Long conferenceId) {
        if (content == null || content.trim().isEmpty()) {
            return;
        }
        
        // 解析帖子中的所有话题标签
        Set<String> topicTitles = topicService.parseTopics(content);
        
        if (topicTitles.isEmpty()) {
            return;
        }
        
        // 获取或创建话题，并收集话题ID
        List<Long> topicIds = new ArrayList<>();
        for (String title : topicTitles) {
            Long topicId = topicService.getOrCreateTopic(title, conferenceId);
            if (topicId != null) {
                topicIds.add(topicId);
            }
        }
        
        // 批量增加话题热度
        if (!topicIds.isEmpty()) {
            System.out.println("===== 增加话题热度，话题数量: " + topicIds.size() + ", 话题IDs: " + topicIds + " =====");
            topicService.incrementViewCountBatch(topicIds);
        }
    }
}
