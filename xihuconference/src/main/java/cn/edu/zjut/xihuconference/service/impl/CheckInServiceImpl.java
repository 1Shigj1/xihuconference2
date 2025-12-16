package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.PostMapper;
import cn.edu.zjut.xihuconference.service.CheckInService;
import cn.edu.zjut.xihuconference.service.PointService;
import cn.edu.zjut.xihuconference.service.UserService;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;

/**
 * 打卡服务实现
 */
@Slf4j
@Service
public class CheckInServiceImpl implements CheckInService {
    
    @Autowired
    private PostMapper postMapper;
    
    @Autowired
    private PointService pointService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private RedisUtil redisUtil;
    
    // 积分奖励配置
    private static final int PHOTO_CHECKIN_POINTS = 50;  // 拍照打卡奖励积分
    private static final int LIVE_SHARE_POINTS = 20;     // 直播转发奖励积分
    
    // Redis Key 前缀
    private static final String CHECKIN_KEY_PREFIX = "checkin:";
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Post photoCheckIn(Long userId, Long conferenceId, Long topicId, String content, String images) {
        // 1. 检查是否重复打卡
        if (hasTodayCheckedIn(userId, "PHOTO")) {
            throw new RuntimeException("今日已完成拍照打卡，请明天再来");
        }
        
        // 2. 创建帖子
        Post post = new Post();
        post.setUserId(userId);
        post.setConferenceId(conferenceId);
        post.setTopicId(topicId);
        post.setContent(content);
        post.setImages(images);
        post.setIsRepost(false);  // 原创帖子
        post.setCreateTime(LocalDateTime.now());
        
        postMapper.insert(post);
        log.info("用户[{}]完成拍照打卡，帖子ID={}", userId, post.getId());
        
        // 3. 奖励积分
        pointService.addPoints(userId, PHOTO_CHECKIN_POINTS, 1, "拍照打卡奖励");
        
        // 4. 更新用户总积分
        User user = userService.getById(userId);
        user.setPointsBalance(user.getPointsBalance() + PHOTO_CHECKIN_POINTS);
        userService.updateById(user);
        
        // 5. 记录今日已打卡（Redis缓存，过期时间到今日23:59:59）
        markTodayCheckedIn(userId, "PHOTO");
        
        return post;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Post liveShareCheckIn(Long userId, Long conferenceId, Long topicId, Long liveId, String content) {
        // 1. 检查是否已转发过该直播
        if (hasSharedLive(userId, liveId)) {
            throw new RuntimeException("您已经转发过该直播，无法重复打卡");
        }
        
        // 2. 创建转发帖子
        Post post = new Post();
        post.setUserId(userId);
        post.setConferenceId(conferenceId);
        post.setTopicId(topicId);
        post.setContent(content);
        post.setIsRepost(true);      // 标记为转发
        post.setRefType("LIVE");      // 引用类型：直播
        post.setRefId(liveId);        // 引用的直播ID
        post.setCreateTime(LocalDateTime.now());
        
        postMapper.insert(post);
        log.info("用户[{}]完成直播转发打卡，帖子ID={}，直播ID={}", userId, post.getId(), liveId);
        
        // 3. 奖励积分
        pointService.addPoints(userId, LIVE_SHARE_POINTS, 3, "直播转发打卡奖励");
        
        // 4. 更新用户总积分
        User user = userService.getById(userId);
        user.setPointsBalance(user.getPointsBalance() + LIVE_SHARE_POINTS);
        userService.updateById(user);
        
        // 5. 记录已转发该直播（永久记录，防止重复刷分）
        String shareKey = CHECKIN_KEY_PREFIX + "live_share:" + userId + ":" + liveId;
        redisUtil.set(shareKey, "1", 365, TimeUnit.DAYS);
        
        return post;
    }
    
    @Override
    public boolean hasTodayCheckedIn(Long userId, String checkInType) {
        String todayKey = getTodayCheckInKey(userId, checkInType);
        return redisUtil.hasKey(todayKey);
    }
    
    /**
     * 标记今日已打卡
     */
    private void markTodayCheckedIn(Long userId, String checkInType) {
        String todayKey = getTodayCheckInKey(userId, checkInType);
        
        // 计算到今日23:59:59的秒数
        long secondsUntilMidnight = getSecondsUntilMidnight();
        
        redisUtil.set(todayKey, "1", secondsUntilMidnight, TimeUnit.SECONDS);
    }
    
    /**
     * 检查是否已转发过某直播
     */
    private boolean hasSharedLive(Long userId, Long liveId) {
        String shareKey = CHECKIN_KEY_PREFIX + "live_share:" + userId + ":" + liveId;
        return redisUtil.hasKey(shareKey);
    }
    
    /**
     * 生成今日打卡Redis Key
     */
    private String getTodayCheckInKey(Long userId, String checkInType) {
        String today = LocalDate.now().toString();
        return CHECKIN_KEY_PREFIX + checkInType.toLowerCase() + ":" + userId + ":" + today;
    }
    
    /**
     * 计算到今日23:59:59的秒数
     */
    private long getSecondsUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        return java.time.Duration.between(now, midnight).getSeconds();
    }
}
