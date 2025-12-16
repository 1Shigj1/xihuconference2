package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.ActivityParticipation;
import cn.edu.zjut.xihuconference.mapper.ActivityMapper;
import cn.edu.zjut.xihuconference.mapper.ActivityParticipationMapper;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.CommentService;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 活动Service实现
 */
@Service
public class ActivityServiceImpl extends ServiceImpl<ActivityMapper, Activity> implements ActivityService {
    
    @Autowired
    private ActivityParticipationMapper participationMapper;
    
    @Autowired
    private InteractionLogService interactionLogService;
    
    @Autowired
    private CommentService commentService;
    
    @Override
    public Page<Activity> pageList(Long current, Long size, Long conferenceId, String category, Integer status) {
        Page<Activity> page = new Page<>(current, size);
        LambdaQueryWrapper<Activity> queryWrapper = new LambdaQueryWrapper<>();
        
        if (conferenceId != null) {
            queryWrapper.eq(Activity::getConferenceId, conferenceId);
        }
        if (category != null && !category.isEmpty()) {
            queryWrapper.eq(Activity::getCategory, category);
        }
        if (status != null) {
            queryWrapper.eq(Activity::getStatus, status);
        }
        
        queryWrapper.orderByDesc(Activity::getCreateTime);
        return this.page(page, queryWrapper);
    }
    
    @Override
    public Map<String, Object> getActivityStatistics(Long activityId) {
        // 检查活动是否存在
        Activity activity = this.getById(activityId);
        if (activity == null) {
            return null;
        }
        
        Map<String, Object> statistics = new HashMap<>();
        
        // 基本信息
        statistics.put("activityId", activityId);
        statistics.put("activityTitle", activity.getTitle());
        
        // 报名统计 - 直接查询数据库
        LambdaQueryWrapper<ActivityParticipation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ActivityParticipation::getActivityId, activityId);
        long participantCount = participationMapper.selectCount(wrapper);
        statistics.put("participantCount", participantCount);
        statistics.put("registrationCount", participantCount); // 报名人数
        
        // 互动统计 - 从 interaction_logs 表统计
        long viewCount = interactionLogService.countByTarget("ACTIVITY", activityId, "VIEW");      // 浏览量
        long likeCount = interactionLogService.countByTarget("ACTIVITY", activityId, "LIKE");      // 点赞数
        long shareCount = interactionLogService.countByTarget("ACTIVITY", activityId, "SHARE");    // 分享次数
        long favoriteCount = interactionLogService.countByTarget("ACTIVITY", activityId, "FAVORITE"); // 收藏次数
        
        statistics.put("viewCount", viewCount);
        statistics.put("likeCount", likeCount);
        statistics.put("shareCount", shareCount);
        statistics.put("favoriteCount", favoriteCount);
        
        // 评论统计 - 从 comments 表统计
        long commentCount = commentService.countByTarget("ACTIVITY", activityId);
        statistics.put("commentCount", commentCount);
        
        // 活动状态
        statistics.put("status", activity.getStatus());
        statistics.put("isPaid", activity.getIsPaid());
        if (activity.getIsPaid()) {
            statistics.put("price", activity.getPrice());
        }
        
        // 名额信息（如果有限制）
        if (activity.getMaxParticipants() != null && activity.getMaxParticipants() > 0) {
            statistics.put("maxParticipants", activity.getMaxParticipants());
            statistics.put("remainingQuota", activity.getMaxParticipants() - participantCount);
            statistics.put("registrationRate", 
                Math.round(participantCount * 10000.0 / activity.getMaxParticipants()) / 100.0);
        }
        
        return statistics;
    }
}
