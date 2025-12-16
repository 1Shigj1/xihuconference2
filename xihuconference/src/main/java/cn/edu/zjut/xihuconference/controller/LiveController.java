package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import cn.edu.zjut.xihuconference.dto.LiveStreamDTO;
import cn.edu.zjut.xihuconference.dto.ShareRequest;
import cn.edu.zjut.xihuconference.dto.PosterRequest;
import cn.edu.zjut.xihuconference.entity.LiveReplay;
import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.service.LiveReplayService;
import cn.edu.zjut.xihuconference.service.MinioService;
import cn.edu.zjut.xihuconference.service.PostService;
import cn.edu.zjut.xihuconference.service.PosterService;
import cn.edu.zjut.xihuconference.service.SRSService;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import cn.edu.zjut.xihuconference.service.LiveConcurrentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 直播Controller
 * 注: 实时聊天、提问等功能需要WebSocket支持,这里只实现基础接口
 */
@Slf4j
@RestController
@RequestMapping("/api/live")
@CrossOrigin
public class LiveController {

    @Autowired
    private LiveReplayService liveService;

    @Autowired
    private PostService postService;

    @Autowired
    private PosterService posterService;

    @Autowired
    private InteractionLogService interactionLogService;
    
    @Autowired
    private LiveConcurrentService liveConcurrentService;
    
    @Autowired
    private SRSService srsService;
    
    @Autowired
    private MinioService minioService;

    @Autowired
    private cn.edu.zjut.xihuconference.mapper.AgendaItemMapper agendaItemMapper;

    @Autowired
    private cn.edu.zjut.xihuconference.mapper.ConferenceAgendaMapper conferenceAgendaMapper;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.ConferenceService conferenceService;

    /**
     * 上传直播封面图片
     */
    @PostMapping("/upload-cover")
    public Result<String> uploadCover(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        
        try {
            // 使用统一的路径配置上传到 replays/images 目录
            String coverUrl = minioService.uploadFile(file, MinioPathConfig.REPLAY_IMAGE_PATH);
            return Result.success(coverUrl);
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取直播流列表
     */
    @GetMapping("/streams")
    public Result<List<Map<String, Object>>> getStreams(
            @RequestParam(required = false) Long conferenceId,
            @RequestParam(required = false) Integer status) {
        
        List<LiveReplay> list = liveService.lambdaQuery()
                .eq(conferenceId != null, LiveReplay::getConferenceId, conferenceId)
                .eq(status != null, LiveReplay::getStatus, status)
                .orderByDesc(LiveReplay::getCreateTime)
                .list();
        
        List<Map<String, Object>> resultList = list.stream()
                .map(this::convertToMap)
                .collect(java.util.stream.Collectors.toList());
        
        return Result.success(resultList);
    }

    /**
     * 创建SRS直播流
     */
    @PostMapping("/stream/create")
    public Result<LiveStreamDTO> createLiveStream(@RequestBody LiveStreamDTO request) {
        if (request.getConferenceId() == null || request.getTitle() == null) {
            return Result.error("会议ID和标题不能为空");
        }
        
        try {
            // 1. 先在数据库创建直播记录
            LiveReplay liveReplay = new LiveReplay();
            liveReplay.setConferenceId(request.getConferenceId());
            liveReplay.setAgendaId(request.getAgendaId());  // 保存议程ID
            liveReplay.setTitle(request.getTitle());
            liveReplay.setCoverImg(request.getCoverImg());  // 保存封面图片URL
            liveReplay.setStatus(0);  // 未开始
            liveReplay.setViewCount(0);
            liveReplay.setLikeCount(0);
            liveReplay.setCreateTime(LocalDateTime.now());  // 设置创建时间
            liveService.save(liveReplay);
            
            // 2. 设置liveId并创建直播流
            request.setLiveId(liveReplay.getId());
            LiveStreamDTO stream = srsService.createLiveStream(request);
            return Result.success(stream);
        } catch (Exception e) {
            return Result.error("创建直播流失败: " + e.getMessage());
        }
    }
    
    /**
     * 开始直播(更新状态为直播中)
     */
    @PostMapping("/stream/{id}/start")
    public Result<String> startLiveStream(@PathVariable Long id) {
        try {
            srsService.startStream(id);
            return Result.success("直播已开始");
        } catch (Exception e) {
            return Result.error("开始直播失败: " + e.getMessage());
        }
    }
    
    /**
     * 停止直播(结束推流并保存录制)
     * 注意: 此接口仅供管理员手动结束直播时调用
     * 不应在页面关闭、推流断开等事件中自动调用
     */
    @PostMapping("/stream/{id}/stop")
    public Result<String> stopLiveStream(@PathVariable Long id) {
        // 打印完整调用栈,用于诊断谁调用了此接口
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        log.warn("==================== 停止直播接口被调用 ====================");
        log.warn("LiveId: {}", id);
        log.warn("调用栈:");
        for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
            log.warn("  {}", stackTrace[i]);
        }
        log.warn("============================================================");
        
        try {
            // TODO: 添加管理员权限验证
            // if (!currentUser.isAdmin()) {
            //     return Result.error("无权限:仅管理员可结束直播");
            // }
            
            srsService.stopStream(id);
            log.info("管理员手动结束直播: liveId={}", id);
            return Result.success("直播已结束,正在处理录制文件");
        } catch (Exception e) {
            log.error("停止直播失败: liveId={}", id, e);
            return Result.error("停止直播失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取直播流信息(推流/播放地址)
     */
    @GetMapping("/stream/{id}/info")
    public Result<LiveStreamDTO> getStreamInfo(@PathVariable Long id) {
        try {
            LiveStreamDTO info = srsService.getStreamInfo(id);
            return Result.success(info);
        } catch (Exception e) {
            return Result.error("获取直播流信息失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建直播(兼容旧接口,模拟生成推流/播放地址)
     */
    @PostMapping("/create")
    public Result<LiveReplay> createLive(@RequestBody LiveReplay live) {
        if (live.getConferenceId() == null || live.getTitle() == null) {
            return Result.error("参数错误");
        }

        // 模拟生成StreamKey
        String streamKey = "conf" + live.getConferenceId() + "_" + System.currentTimeMillis();
        
        // 模拟生成推流地址 (实际应调用云厂商API)
        String pushUrl = "rtmp://push.xihuconference.com/live/" + streamKey;
        
        // 模拟生成播放地址 (HLS)
        String playUrl = "http://play.xihuconference.com/live/" + streamKey + ".m3u8";
        
        live.setPushUrl(pushUrl);
        live.setVideoUrl(playUrl);
        live.setStatus(0); // 默认为预告状态
        live.setViewCount(0);
        live.setLikeCount(0); // 初始化点赞数为0
        
        boolean success = liveService.save(live);
        return success ? Result.success(live) : Result.error("创建失败");
    }

    /**
     * 更新直播状态
     */
    @PutMapping("/status")
    public Result<String> updateStatus(@RequestBody LiveReplay live) {
        if (live.getId() == null || live.getStatus() == null) {
            return Result.error("参数错误");
        }
        
        boolean success = liveService.updateById(live);
        return success ? Result.success("状态更新成功") : Result.error("更新失败");
    }

    /**
     * 获取直播详情（使用高并发优化）
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id, @RequestParam(required = false) Long userId) {
        LiveReplay live = liveService.getById(id);
        
        if (live != null) {
            if (userId != null) {
                // 用户进入直播间（高并发统计）
                liveConcurrentService.userEnterLive(id, userId);
            }
            return Result.success(convertToMap(live));
        }
        
        return Result.error("直播不存在");
    }

    /**
     * 将实体转换为Map并填充额外信息
     */
    private Map<String, Object> convertToMap(LiveReplay live) {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", live.getId());
        map.put("conferenceId", live.getConferenceId());
        map.put("agendaId", live.getAgendaId());
        map.put("title", live.getTitle());
        map.put("coverImg", live.getCoverImg());
        map.put("pushUrl", live.getPushUrl());
        map.put("videoUrl", live.getVideoUrl());
        map.put("status", live.getStatus());
        map.put("viewCount", live.getViewCount());
        map.put("likeCount", live.getLikeCount());
        map.put("createTime", live.getCreateTime());
        map.put("startTime", live.getStartTime());
        map.put("endTime", live.getEndTime());
        
        try {
            // 填充会议名称
            if (live.getConferenceId() != null) {
                cn.edu.zjut.xihuconference.entity.Conference conference = conferenceService.getById(live.getConferenceId());
                if (conference != null) {
                    map.put("conferenceName", conference.getName());
                }
            }
            
            // 填充议程名称和时间段
            if (live.getAgendaId() != null) {
                // 直接查询大会议程(ConferenceAgenda)
                cn.edu.zjut.xihuconference.entity.ConferenceAgenda agenda = conferenceAgendaMapper.selectById(live.getAgendaId());
                if (agenda != null) {
                    map.put("agendaName", agenda.getTitle());
                    map.put("agendaStartTime", agenda.getStartTime());
                    map.put("agendaEndTime", agenda.getEndTime());
                }
            }
            
            // 如果是直播中，从Redis获取实时数据覆盖DB数据
            if (live.getStatus() != null && live.getStatus() == 1) {
                Map<String, Object> stats = liveConcurrentService.getLiveStatistics(live.getId());
                if (stats != null) {
                    if (stats.get("viewCount") != null) {
                        map.put("viewCount", stats.get("viewCount"));
                    }
                    if (stats.get("likeCount") != null) {
                        map.put("likeCount", stats.get("likeCount"));
                    }
                }
            }
        } catch (Exception e) {
            log.error("填充直播额外信息失败: liveId={}", live.getId(), e);
        }
        
        return map;
    }
    
    /**
     * 用户进入直播间
     */
    @PostMapping("/{id}/enter")
    public Result<String> enterLive(@PathVariable Long id, @RequestParam Long userId) {
        liveConcurrentService.userEnterLive(id, userId);
        return Result.success("已进入直播间");
    }
    
    /**
     * 用户离开直播间
     */
    @PostMapping("/{id}/leave")
    public Result<String> leaveLive(@PathVariable Long id, @RequestParam Long userId) {
        liveConcurrentService.userLeaveLive(id, userId);
        return Result.success("已离开");
    }
    

    /**
     * 获取直播实时统计
     */
    @GetMapping("/{id}/stats")
    public Result<Map<String, Object>> getLiveStats(@PathVariable Long id) {
        Map<String, Object> stats = liveConcurrentService.getLiveStatistics(id);
        return Result.success(stats);
    }
    
    /**
     * 用户心跳（保持在线状态）
     */
    @PostMapping("/{id}/heartbeat")
    public Result<String> heartbeat(@PathVariable Long id, @RequestParam Long userId) {
        try {
            log.info("💓 收到心跳请求: liveId={}, userId={}", id, userId);
            liveConcurrentService.userHeartbeat(id, userId);
            return Result.success("心跳成功");
        } catch (Exception e) {
            log.error("❌ 心跳处理失败: liveId={}, userId={}", id, userId, e);
            throw e; // 重新抛出，让全局异常处理器捕获
        }
    }
    
    /**
     * 直播结束，同步数据
     */
    @PostMapping("/{id}/end")
    public Result<String> endLive(@PathVariable Long id) {
        liveConcurrentService.syncStatisticsOnLiveEnd(id);
        return Result.success("直播已结束，数据已同步");
    }

    /**
     * 转发直播到社区
     */
    @PostMapping("/share")
    public Result<String> shareLive(@RequestBody ShareRequest request) {
        if (request.getUserId() == null || request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        // 检查直播是否存在
        LiveReplay live = liveService.getById(request.getTargetId());
        if (live == null) {
            return Result.error("直播不存在");
        }
        
        // 创建转发帖子
        Post post = new Post();
        post.setUserId(request.getUserId());
        post.setConferenceId(request.getConferenceId() != null ? request.getConferenceId() : live.getConferenceId());
        post.setTopicId(request.getTopicId());
        post.setContent(request.getContent());
        post.setIsRepost(true);
        post.setRefType("LIVE");
        post.setRefId(request.getTargetId());
        
        boolean success = postService.save(post);
        
        if (success) {
            // 记录分享行为
            interactionLogService.logInteraction(request.getUserId(), "LIVE", request.getTargetId(), "SHARE");
            return Result.success("转发成功");
        }
        
        return Result.error("转发失败");
    }
    
    /**
     * 生成直播海报
     */
    @PostMapping("/poster")
    public Result<String> generatePoster(@RequestBody PosterRequest request) {
        if (request.getTargetId() == null) {
            return Result.error("参数错误");
        }
        
        try {
            request.setTargetType("LIVE");
            String posterUrl = posterService.generatePoster(request);
            
            // 记录分享行为
            if (request.getUserId() != null) {
                interactionLogService.logInteraction(request.getUserId(), "LIVE", request.getTargetId(), "SHARE");
            }
            
            return Result.success(posterUrl);
        } catch (Exception e) {
            return Result.error("生成海报失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新直播信息（管理员）
     * PUT /api/live/manage/{id}
     */
    @PutMapping("/manage/{id}")
    public Result<?> updateLive(@PathVariable Long id, @RequestBody LiveStreamDTO request) {
        try {
            boolean success = srsService.updateLive(id, request);
            if (success) {
                return Result.success("更新成功");
            }
            return Result.error("更新失败");
        } catch (Exception e) {
            return Result.error("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除直播（管理员）
     * DELETE /api/live/manage/{id}
     */
    @DeleteMapping("/manage/{id}")
    public Result<?> deleteLive(@PathVariable Long id) {
        try {
            boolean success = srsService.deleteLive(id);
            if (success) {
                return Result.success("删除成功");
            }
            return Result.error("删除失败，可能直播正在进行中或不存在");
        } catch (Exception e) {
            return Result.error("删除失败: " + e.getMessage());
        }
    }
}

