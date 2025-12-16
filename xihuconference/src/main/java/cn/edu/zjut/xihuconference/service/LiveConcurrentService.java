package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.LiveReplay;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 直播高并发服务
 * 
 * 优化要点：
 * 1. 使用Redis缓存观看人数
 * 2. 使用Redis计数器实时统计点赞数
 * 3. 使用Redis Set管理在线用户列表
 * 4. 异步更新数据库统计
 */
@Slf4j
@Service
public class LiveConcurrentService implements CommandLineRunner {

    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private LiveReplayService liveReplayService;
    
    private static final String LIVE_VIEWER_KEY = "live:viewer:";      // 累计观看人数
    private static final String LIVE_HEARTBEAT_KEY = "live:heartbeat:";  // 心跳总次数（对应like_count）
    private static final String LIVE_ONLINE_KEY = "live:online:";        // 在线用户列表
    private static final String LIVE_STAT_KEY = "live:stat:";            // 统计信息缓存

    /**
     * 应用启动时执行：清理旧的 live:online:* 键（防止数据类型错误）
     */
    @Override
    public void run(String... args) throws Exception {
        try {
            log.info("✨ 清理旧的 Redis live:online:* 键...");
            
            // 获取所有 live:online:* 键
            Set<String> keys = redisUtil.keys(LIVE_ONLINE_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                for (String key : keys) {
                    redisUtil.delete(key);
                    log.info("已删除: {}", key);
                }
                log.info("✅ 清理完成，共删除 {} 个键", keys.size());
            } else {
                log.info("✅ 没有需要清理的键");
            }
        } catch (Exception e) {
            log.warn("⚠️ 清理 Redis 键失败，将在运行时处理: {}", e.getMessage());
        }
    }

    /**
     * 用户进入直播间
     * 
     * @param liveId 直播ID
     * @param userId 用户ID
     */
    public void userEnterLive(Long liveId, Long userId) {
        try {
            log.info("🚺 用户进入直播间开始: liveId={}, userId={}", liveId, userId);
            
            String onlineKey = LIVE_ONLINE_KEY + liveId;
            String viewerKey = LIVE_VIEWER_KEY + liveId;
            
            // 1. 将用户加入在线列表（使用Set防止重复）
            long timestamp = System.currentTimeMillis();
            redisUtil.hSet(onlineKey, userId.toString(), timestamp);
            redisUtil.expire(onlineKey, 2, TimeUnit.HOURS);
            log.info("✅ Redis HSET: key={}, field={}, value={}", onlineKey, userId, timestamp);
            
            // 2. 累计观看人数
            Long viewerCount = redisUtil.increment(viewerKey);
            redisUtil.expire(viewerKey, 24, TimeUnit.HOURS);
            log.info("✅ Redis INCR: key={}, count={}", viewerKey, viewerCount);
            
            log.info("✅ 用户进入直播间成功: liveId={}, userId={}", liveId, userId);
            
        } catch (Exception e) {
            log.error("❌ 用户进入直播间失败: liveId={}, userId={}", liveId, userId, e);
        }
    }

    /**
     * 用户离开直播间
     * 
     * @param liveId 直播ID
     * @param userId 用户ID
     */
    public void userLeaveLive(Long liveId, Long userId) {
        try {
            String onlineKey = LIVE_ONLINE_KEY + liveId;
            
            // 从在线列表移除
            redisUtil.hDelete(onlineKey, userId.toString());
            
            log.info("用户离开直播间: liveId={}, userId={}", liveId, userId);
            
        } catch (Exception e) {
            log.error("用户离开直播间失败: liveId={}, userId={}", liveId, userId, e);
        }
    }

    /**
     * 获取直播统计信息
     * 
     * @param liveId 直播ID
     * @return 统计信息
     */
    public Map<String, Object> getLiveStatistics(Long liveId) {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // 1. 在线人数（当前在直播间的用户）
            String onlineKey = LIVE_ONLINE_KEY + liveId;
            long onlineCount = countOnlineUsers(onlineKey);
            
            // 2. 累计观看人数
            String viewerKey = LIVE_VIEWER_KEY + liveId;
            Object viewerCount = redisUtil.get(viewerKey);
            
            // 3. 心跳总次数（用户主动点击的次数）
            String heartbeatKey = LIVE_HEARTBEAT_KEY + liveId;
            Object heartbeatCount = redisUtil.get(heartbeatKey);
            
            stats.put("onlineCount", onlineCount);
            stats.put("viewCount", viewerCount != null ? Long.parseLong(viewerCount.toString()) : 0L);
            stats.put("likeCount", heartbeatCount != null ? Long.parseLong(heartbeatCount.toString()) : 0L);
            
            // 4. 缓存统计信息（10秒过期，减少Redis访问）
            String statKey = LIVE_STAT_KEY + liveId;
            redisUtil.set(statKey, stats, 10, TimeUnit.SECONDS);
            
        } catch (Exception e) {
            log.error("获取直播统计失败: liveId={}", liveId, e);
        }
        
        return stats;
    }

    /**
     * 获取在线用户数（直接统计Hash中的用户数）
     */
    private long countOnlineUsers(String onlineKey) {
        try {
            // 使用 hGetAll 获取 Hash 类型的数据
            Map<String, Object> onlineData = redisUtil.hGetAll(onlineKey);
            
            if (onlineData != null && !onlineData.isEmpty()) {
                long count = onlineData.size();
                log.info("✅ 在线人数统计: {}", count);
                return count;
            }
            
            log.debug("⚠️ Redis中暂无在线用户: key={}", onlineKey);
            return 0;
        } catch (Exception e) {
            log.error("❌ 统计在线用户失败: key={}", onlineKey, e);
            return 0;
        }
    }

    /**
     * 用户点击心跳（主动鼓掌/点赞）
     * 
     * @param liveId 直播ID
     * @param userId 用户ID
     */
    public void userHeartbeat(Long liveId, Long userId) {
        try {
            String heartbeatKey = LIVE_HEARTBEAT_KEY + liveId;
            
            // 累加心跳总次数
            Long count = redisUtil.incr(heartbeatKey);
            redisUtil.expire(heartbeatKey, 24, TimeUnit.HOURS);
            
            log.info("💓 用户点击心跳: liveId={}, userId={}, 心跳次数={}", 
                liveId, userId, count);
            
        } catch (Exception e) {
            log.error("用户心跳失败: liveId={}, userId={}", liveId, userId, e);
        }
    }

    /**
     * 直播结束，同步所有统计数据到数据库
     * 
     * @param liveId 直播ID
     */
    public void syncStatisticsOnLiveEnd(Long liveId) {
        try {
            log.info("🏁 开始同步直播统计数据: liveId={}", liveId);
            
            // 1. 获取Redis中的实时数据
            Map<String, Object> stats = getLiveStatistics(liveId);
            log.info("📊 Redis统计数据: {}", stats);
            
            // 额外记录单独的Redis键值
            String viewerKey = LIVE_VIEWER_KEY + liveId;
            String heartbeatKey = LIVE_HEARTBEAT_KEY + liveId;
            Object viewerValue = redisUtil.get(viewerKey);
            Object heartbeatValue = redisUtil.get(heartbeatKey);
            log.info("🔑 Redis原始数据 - viewerKey={}, value={}", viewerKey, viewerValue);
            log.info("🔑 Redis原始数据 - heartbeatKey={}, value={}", heartbeatKey, heartbeatValue);
            
            // 2. 同步到数据库
            LiveReplay live = liveReplayService.getById(liveId);
            if (live != null) {
                // 保存旧值用于日志对比
                int oldViewCount = live.getViewCount() != null ? live.getViewCount() : 0;
                int oldLikeCount = live.getLikeCount() != null ? live.getLikeCount() : 0;
                log.info("📋 数据库旧值 - viewCount={}, likeCount={}", oldViewCount, oldLikeCount);
                
                // 更新为Redis中的最新值
                int newViewCount = stats.get("viewCount") != null ? ((Long) stats.get("viewCount")).intValue() : 0;
                int newLikeCount = stats.get("likeCount") != null ? ((Long) stats.get("likeCount")).intValue() : 0;
                log.info("🆕 准备写入数据库 - viewCount={}, likeCount={}", newViewCount, newLikeCount);
                
                live.setViewCount(newViewCount);
                live.setLikeCount(newLikeCount);
                live.setStatus(2); // 已结束
                live.setEndTime(java.time.LocalDateTime.now()); // 设置结束时间
                
                boolean updateResult = liveReplayService.updateById(live);
                log.info("📦 数据库更新结果: {}", updateResult);
                
                // 再次查询验证
                LiveReplay updated = liveReplayService.getById(liveId);
                log.info("✅ 数据库同步成功: liveId={}", liveId);
                log.info("🔍 验证数据库最终值 - viewCount={}, likeCount={}, status={}", 
                    updated.getViewCount(), updated.getLikeCount(), updated.getStatus());
                log.info("📈 累计观看人数: {} -> {} (+{})", oldViewCount, newViewCount, newViewCount - oldViewCount);
                log.info("💓 心跳总次数: {} -> {} (+{})", oldLikeCount, newLikeCount, newLikeCount - oldLikeCount);
            } else {
                log.warn("⚠️ 直播不存在: liveId={}", liveId);
            }
            
            // 3. 清理Redis数据
            cleanupLiveData(liveId);
            
            log.info("✅ 直播统计数据同步完成: liveId={}", liveId);
            
        } catch (Exception e) {
            log.error("❌ 同步直播统计失败: liveId={}", liveId, e);
            throw new RuntimeException("同步直播统计失败: " + e.getMessage(), e);
        }
    }

    /**
     * 清理直播数据
     */
    private void cleanupLiveData(Long liveId) {
        log.info("🧹 开始清理Redis数据: liveId={}", liveId);
        
        String viewerKey = LIVE_VIEWER_KEY + liveId;
        String heartbeatKey = LIVE_HEARTBEAT_KEY + liveId;  // 修改为 heartbeat
        String onlineKey = LIVE_ONLINE_KEY + liveId;
        String statKey = LIVE_STAT_KEY + liveId;
        
        // 删除前记录最终数据
        Object viewCount = redisUtil.get(viewerKey);
        Object heartbeatCount = redisUtil.get(heartbeatKey);  // 修改为 heartbeat
        Map<String, Object> onlineData = redisUtil.hGetAll(onlineKey);
        
        log.info("📊 最终Redis数据 - 累计观看: {}, 心跳次数: {}, 在线用户: {}", 
            viewCount, heartbeatCount, onlineData != null ? onlineData.size() : 0);
        
        // 删除所有Redis键
        redisUtil.delete(viewerKey);
        redisUtil.delete(heartbeatKey);  // 修改为 heartbeat
        redisUtil.delete(onlineKey);
        redisUtil.delete(statKey);
        
        log.info("✅ Redis数据清理完成: liveId={}", liveId);
    }

    /**
     * 获取直播间在线用户列表（用于管理）
     */
    public Map<String, Long> getOnlineUsers(Long liveId) {
        String onlineKey = LIVE_ONLINE_KEY + liveId;
        Map<String, Long> users = new HashMap<>();
        
        // 这里应该遍历Hash获取所有用户
        // 简化实现，实际需要调用 hGetAll
        
        return users;
    }

    /**
     * 清理过期用户（定时任务调用）
     * 清理5分钟未活跃的用户
     */
    public void cleanupInactiveUsers(Long liveId) {
        // 遍历在线用户，清理过期用户（5分钟未活跃）
        // 实际实现需要遍历Hash中的所有用户并检查时间戳
        
        log.info("清理过期用户: liveId={}", liveId);
    }
}
