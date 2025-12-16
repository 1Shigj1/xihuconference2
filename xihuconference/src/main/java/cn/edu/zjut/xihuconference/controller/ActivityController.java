package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.dto.ActivityJoinRequest;
import cn.edu.zjut.xihuconference.dto.CommentRequest;
import cn.edu.zjut.xihuconference.dto.InteractionRequest;
import cn.edu.zjut.xihuconference.dto.ShareRequest;
import cn.edu.zjut.xihuconference.dto.PosterRequest;
import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.Comment;
import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.service.ActivityParticipationService;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.CommentService;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import cn.edu.zjut.xihuconference.service.NotificationService;
import cn.edu.zjut.xihuconference.service.PostService;
import cn.edu.zjut.xihuconference.service.PosterService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 活动管理Controller
 */
@RestController
@RequestMapping("/api/activity")
@CrossOrigin
public class ActivityController {
    
    @Autowired
    private ActivityService activityService;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("activityParticipationServiceV2")
    private ActivityParticipationService participationService;
    
    @Autowired
    private InteractionLogService interactionLogService;
    
    @Autowired
    private CommentService commentService;
    
    @Autowired
    private PostService postService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private PosterService posterService;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("orderServiceV2")
    private cn.edu.zjut.xihuconference.service.OrderService orderService;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.ActivityQuotaService activityQuotaService;
    
    /**
     * 获取活动剩余名额
     */
    @GetMapping("/{activityId}/quota")
    public Result<cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO> getActivityQuota(@PathVariable Long activityId) {
        cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO quota = activityQuotaService.getQuotaDetail(activityId);
        if (quota == null) {
            return Result.error("活动不存在或未设置名额限制");
        }
        return Result.success(quota);
    }
    
    /**
     * 批量获取活动剩余名额
     */
    @PostMapping("/quota/batch")
    public Result<List<cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO>> batchGetActivityQuota(@RequestBody List<Long> activityIds) {
        List<cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO> quotas = activityQuotaService.batchGetQuotaDetails(activityIds);
        return Result.success(quotas);
    }
    
    /**
     * 分页查询活动列表
     */
    @GetMapping("/page")
    public Result<Page<Activity>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long conferenceId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status) {
        Page<Activity> page = activityService.pageList(current, size, conferenceId, category, status);
        return Result.success(page);
    }
    
    /**
     * 查询所有活动
     */
    @GetMapping("/list")
    public Result<List<Activity>> list(@RequestParam(required = false) Long conferenceId) {
        List<Activity> list;
        if (conferenceId != null) {
            list = activityService.lambdaQuery()
                    .eq(Activity::getConferenceId, conferenceId)
                    .orderByDesc(Activity::getCreateTime)
                    .list();
        } else {
            list = activityService.list();
        }
        return Result.success(list);
    }
    
    /**
     * 根据ID查询活动
     */
    @GetMapping("/{id}")
    public Result<Activity> getById(@PathVariable Long id) {
        Activity activity = activityService.getById(id);
        if (activity != null) {
            return Result.success(activity);
        }
        return Result.error("活动不存在");
    }
    
    /**
     * 新增活动
     */
    @PostMapping
    public Result<String> add(@RequestBody Activity activity) {
        boolean success = activityService.save(activity);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }
    
    /**
     * 修改活动
     */
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Activity activity) {
        // 确保ID一致
        activity.setId(id);
        boolean success = activityService.updateById(activity);
        if (success) {
            // 更新后清除活动名额缓存
            activityQuotaService.clearQuotaCache(id);
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }
    
    /**
     * 删除活动
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = activityService.removeById(id);
        if (success) {
            // 删除后清除活动名额缓存
            activityQuotaService.clearQuotaCache(id);
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
    
    /**
     * 活动报名
     */
    @PostMapping("/join")
    public Result<String> joinActivity(@RequestBody ActivityJoinRequest request) {
        if (request.getUserId() == null || request.getActivityId() == null) {
            return Result.error("参数错误");
        }
        
        // 检查活动是否存在
        Activity activity = activityService.getById(request.getActivityId());
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        // 如果是免费活动,直接报名
        if (!activity.getIsPaid()) {
            // 使用前端传递的渠道来源，默认为WEB
            String sourceType = request.getSourceType() != null ? request.getSourceType() : "WEB";
            boolean success = participationService.joinActivity(
                    request.getUserId(), 
                    request.getActivityId(), 
                    sourceType);
            return success ? Result.success("报名成功") : Result.error("报名失败");
        }
        
        // 付费活动需要先创建订单
        return Result.error("付费活动请先创建订单");
    }

    /**
     * 查询活动参与状态
     */
    @GetMapping("/{id}/status")
    public Result<Map<String, Object>> getActivityStatus(
            @PathVariable Long id,
            @RequestParam Long userId) {
        boolean hasJoined = participationService.hasJoined(userId, id);
        boolean hasLiked = interactionLogService.hasInteraction(userId, "ACTIVITY", id, "LIKE");
        
        Map<String, Object> status = new HashMap<>();
        status.put("hasJoined", hasJoined);
        status.put("hasLiked", hasLiked);
        status.put("likeCount", interactionLogService.countByTarget("ACTIVITY", id, "LIKE"));
        status.put("commentCount", commentService.countByTarget("ACTIVITY", id));
        
        // 查询订单状态（针对付费活动）
        Activity activity = activityService.getById(id);
        if (activity != null && activity.getIsPaid()) {
            Order order = orderService.lambdaQuery()
                    .eq(Order::getUserId, userId)
                    .eq(Order::getActivityId, id)
                    .orderByDesc(Order::getCreateTime)
                    .last("LIMIT 1")
                    .one();
            
            if (order != null) {
                status.put("orderStatus", order.getStatus());
                status.put("orderNo", order.getOrderNo());
                status.put("orderId", order.getId());
                // 如果订单是待支付状态（0），且未超时，视为待支付
                // 如果订单已支付（1），视为已报名（即使participation可能延迟）
                if (order.getStatus() == 1) {
                    status.put("hasJoined", true); // 强制设为已报名
                }
            }
        }
        
        return Result.success(status);
    }

    /**
     * 取消报名（仅限免费活动）
     */
    @PostMapping("/cancel")
    public Result<String> cancelJoin(@RequestBody ActivityJoinRequest request) {
        if (request.getUserId() == null || request.getActivityId() == null) {
            return Result.error("参数错误");
        }
        
        Activity activity = activityService.getById(request.getActivityId());
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        if (activity.getIsPaid()) {
            return Result.error("付费活动无法直接取消，请联系客服退款");
        }
        
        boolean success = participationService.cancelActivity(request.getUserId(), request.getActivityId());
        if (success) {
            return Result.success("取消报名成功");
        }
        return Result.error("取消报名失败，可能未报名");
    }
    
    /**
     * 获取活动报名渠道统计
     */
    @GetMapping("/{id}/channel-statistics")
    public Result<List<cn.edu.zjut.xihuconference.vo.ChannelStatVO>> getChannelStatistics(
            @PathVariable Long id) {
        List<cn.edu.zjut.xihuconference.vo.ChannelStatVO> statistics = 
                participationService.getChannelStatistics(id);
        return Result.success("查询成功", statistics);
    }
    
    /**
     * 获取活动综合统计（参与人数、报名人数、点赞数、评论数等）
     */
    @GetMapping("/{id}/statistics")
    public Result<Map<String, Object>> getActivityStatistics(@PathVariable Long id) {
        Map<String, Object> statistics = activityService.getActivityStatistics(id);
        if (statistics == null) {
            return Result.error("活动不存在");
        }
        return Result.success("查询成功", statistics);
    }
    
    /**
     * 点赞/取消点赞活动或活动评论
     */
    @PostMapping("/like")
    public Result<String> likeActivity(@RequestBody InteractionRequest request) {
        if (request.getUserId() == null || request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        // 如果没有指定类型，默认为活动
        String targetType = request.getTargetType() != null ? request.getTargetType() : "ACTIVITY";
        
        boolean hasLiked = interactionLogService.hasInteraction(
                request.getUserId(), targetType, request.getTargetId(), "LIKE");
        
        boolean success;
        String message;
        
        if (hasLiked) {
            // 取消点赞
            success = interactionLogService.removeInteraction(
                    request.getUserId(), targetType, request.getTargetId(), "LIKE");
            message = success ? "取消点赞成功" : "操作失败";
        } else {
            // 点赞
            success = interactionLogService.logInteraction(
                    request.getUserId(), targetType, request.getTargetId(), "LIKE");
            message = success ? "点赞成功" : "操作失败";
            
            // 触发点赞通知
            if (success) {
                try {
                    if ("COMMENT".equals(targetType)) {
                        // 评论点赞通知
                        notificationService.createCommentLikeNotification(request.getTargetId(), request.getUserId());
                    }
                    // 注意：活动点赞不通知，因为Activity表没有userId字段
                } catch (Exception e) {
                    // 通知失败不影响主业务
                    System.err.println("创建点赞通知失败: " + e.getMessage());
                }
            }
        }
        
        return success ? Result.success(message) : Result.error(message);
    }
    
    /**
     * 评论活动
     */
    @PostMapping("/comment")
    public Result<String> commentActivity(@RequestBody CommentRequest request) {
        System.out.println("========== 活动评论接口被调用 ==========");
        System.out.println("UserId: " + request.getUserId());
        System.out.println("TargetId: " + request.getTargetId());
        System.out.println("Content: " + request.getContent());
        System.out.println("ParentId: " + request.getParentId());
        
        if (request.getUserId() == null || request.getTargetId() == null 
                || request.getContent() == null || request.getContent().isEmpty()) {
            return Result.error("参数错误");
        }
        
        Comment comment = new Comment();
        comment.setUserId(request.getUserId());
        comment.setTargetType("ACTIVITY");
        comment.setTargetId(request.getTargetId());
        comment.setContent(request.getContent());
        comment.setParentId(request.getParentId());
        
        boolean success = commentService.save(comment);
        
        System.out.println("=== 评论保存结果 ===");
        System.out.println("保存成功: " + success);
        System.out.println("评论ID: " + comment.getId());
        System.out.println("评论ParentId: " + comment.getParentId());
        
        // 创建通知（仅在回复别人的评论时）
        if (success && comment.getParentId() != null && comment.getParentId() > 0) {
            System.out.println(">>> 检测到这是一条回复评论，准备创建通知");
            
            if (comment.getId() == null) {
                System.err.println("!!! 错误：评论ID为null，无法创建通知");
            } else {
                System.out.println(">>> 调用 createActivityCommentReplyNotification");
                System.out.println("    - commentId(被回复的): " + comment.getParentId());
                System.out.println("    - replyId(新评论): " + comment.getId());
                System.out.println("    - fromUserId: " + request.getUserId());
                
                try {
                    notificationService.createActivityCommentReplyNotification(
                        comment.getParentId(), 
                        comment.getId(), 
                        request.getUserId(), 
                        request.getContent()
                    );
                    System.out.println(">>> 通知创建完成");
                } catch (Exception e) {
                    System.err.println("!!! 创建通知时发生异常:");
                    e.printStackTrace();
                }
            }
        } else if (success) {
            System.out.println(">>> 这是直接评论活动，不创建通知");
        }
        
        System.out.println("========== 活动评论接口处理完成 ==========");
        return success ? Result.success("评论成功") : Result.error("评论失败");
    }
    
    /**
     * 获取活动评论列表
     */
    @GetMapping("/{id}/comments")
    public Result<List<Comment>> getActivityComments(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        List<Comment> comments = commentService.getComments("ACTIVITY", id);
        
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
     * 转发活动到社区
     */
    @PostMapping("/share")
    public Result<String> shareActivity(@RequestBody ShareRequest request) {
        if (request.getUserId() == null || request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        // 检查活动是否存在
        Activity activity = activityService.getById(request.getTargetId());
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        // 创建转发帖子
        Post post = new Post();
        post.setUserId(request.getUserId());
        post.setConferenceId(request.getConferenceId() != null ? request.getConferenceId() : activity.getConferenceId());
        post.setTopicId(request.getTopicId());
        post.setContent(request.getContent());
        post.setIsRepost(true);
        post.setRefType("ACTIVITY");
        post.setRefId(request.getTargetId());
        
        boolean success = postService.save(post);
        
        if (success) {
            // 记录分享行为
            interactionLogService.logInteraction(request.getUserId(), "ACTIVITY", request.getTargetId(), "SHARE");
            return Result.success("转发成功");
        }
        
        return Result.error("转发失败");
    }
    
    /**
     * 生成活动海报
     */
    @PostMapping("/poster")
    public Result<String> generatePoster(@RequestBody PosterRequest request) {
        if (request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        try {
            request.setTargetType("ACTIVITY");
            String posterUrl = posterService.generatePoster(request);
            
            // 记录分享行为
            if (request.getUserId() != null) {
                interactionLogService.logInteraction(request.getUserId(), "ACTIVITY", request.getTargetId(), "SHARE");
            }
            
            return Result.success(posterUrl);
        } catch (Exception e) {
            return Result.error("生成海报失败: " + e.getMessage());
        }
    }
    
    /**
     * 记录活动浏览
     */
    @PostMapping("/view")
    public Result<Void> viewActivity(@RequestBody Map<String, Object> request) {
        Long userId = request.get("userId") != null ? Long.valueOf(request.get("userId").toString()) : null;
        Long activityId = request.get("activityId") != null ? Long.valueOf(request.get("activityId").toString()) : null;
        
        if (activityId == null) {
            return Result.error("参数错误");
        }
        
        try {
            // 记录浏览行为(游客也可以浏览,userId可为空)
            if (userId != null) {
                interactionLogService.logInteraction(userId, "ACTIVITY", activityId, "VIEW");
            }
            return Result.success();
        } catch (Exception e) {
            return Result.error("记录浏览失败: " + e.getMessage());
        }
    }
    
    /**
     * 收藏/取消收藏活动
     */
    @PostMapping("/favorite")
    public Result<Map<String, Object>> favoriteActivity(@RequestBody Map<String, Object> request) {
        Long userId = request.get("userId") != null ? Long.valueOf(request.get("userId").toString()) : null;
        Long activityId = request.get("activityId") != null ? Long.valueOf(request.get("activityId").toString()) : null;
        
        if (userId == null || activityId == null) {
            return Result.error("参数错误");
        }
        
        try {
            boolean isFavorited = interactionLogService.toggleInteraction(userId, "ACTIVITY", activityId, "FAVORITE");
            Map<String, Object> data = new HashMap<>();
            data.put("isFavorited", isFavorited);
            data.put("favoriteCount", interactionLogService.countByTarget("ACTIVITY", activityId, "FAVORITE"));
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("操作失败: " + e.getMessage());
        }
    }
}
