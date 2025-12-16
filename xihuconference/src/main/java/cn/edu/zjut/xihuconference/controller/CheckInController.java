package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.service.CheckInService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 打卡功能控制器
 * 支持拍照打卡和直播转发打卡
 */
@RestController
@RequestMapping("/api/checkin")
@CrossOrigin
public class CheckInController {
    
    @Autowired
    private CheckInService checkInService;
    
    /**
     * 拍照打卡（线下参会者）
     * 
     * 业务说明：
     * - 线下用户在会场拍照发布到社区，证明"我来过"
     * - 每天限制打卡1次，防止刷积分
     * - 成功后奖励50积分
     * 
     * 请求示例：
     * {
     *   "userId": 1,
     *   "conferenceId": 1,
     *   "topicId": 1,  // 关联话题（如 #西湖论剑现场直击）
     *   "content": "西湖论剑现场，科技感满满！",
     *   "images": "[\"https://xxx.jpg\", \"https://yyy.jpg\"]"  // JSON数组字符串
     * }
     */
    @PostMapping("/photo")
    public Result<Post> photoCheckIn(@RequestBody Map<String, Object> params) {
        try {
            Long userId = Long.valueOf(params.get("userId").toString());
            Long conferenceId = Long.valueOf(params.get("conferenceId").toString());
            Long topicId = params.get("topicId") != null ? Long.valueOf(params.get("topicId").toString()) : null;
            String content = params.get("content").toString();
            String images = params.get("images").toString();
            
            Post post = checkInService.photoCheckIn(userId, conferenceId, topicId, content, images);
            
            return Result.success("拍照打卡成功！积分+50", post);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("打卡失败：" + e.getMessage());
        }
    }
    
    /**
     * 直播转发打卡（线上参会者）
     * 
     * 业务说明：
     * - 线上用户将正在观看的直播转发到社区，证明"我在云端参会"
     * - 每个直播只能转发1次，防止重复刷积分
     * - 成功后奖励20积分
     * 
     * 请求示例：
     * {
     *   "userId": 1,
     *   "conferenceId": 1,
     *   "topicId": 1,  // 可选，关联话题
     *   "liveId": 5,   // 直播ID
     *   "content": "我正在观看西湖论剑直播，干货满满！"  // 可选，默认文案由前端生成
     * }
     */
    @PostMapping("/live-share")
    public Result<Post> liveShareCheckIn(@RequestBody Map<String, Object> params) {
        try {
            Long userId = Long.valueOf(params.get("userId").toString());
            Long conferenceId = Long.valueOf(params.get("conferenceId").toString());
            Long topicId = params.get("topicId") != null ? Long.valueOf(params.get("topicId").toString()) : null;
            Long liveId = Long.valueOf(params.get("liveId").toString());
            
            // 如果前端没传content，使用默认文案
            String content = params.getOrDefault("content", "我正在观看西湖论剑直播，干货满满！").toString();
            
            Post post = checkInService.liveShareCheckIn(userId, conferenceId, topicId, liveId, content);
            
            return Result.success("转发成功！积分+20", post);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("转发失败：" + e.getMessage());
        }
    }
    
    /**
     * 检查今日是否已打卡
     * 
     * 用途：前端判断是否显示打卡按钮或提示用户
     * 
     * 请求示例：
     * GET /api/checkin/status?userId=1&type=PHOTO
     * GET /api/checkin/status?userId=1&type=LIVE_SHARE
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> getCheckInStatus(
            @RequestParam Long userId,
            @RequestParam String type) {
        
        boolean hasCheckedIn = checkInService.hasTodayCheckedIn(userId, type);
        
        return Result.success(Map.of(
            "hasCheckedIn", hasCheckedIn,
            "message", hasCheckedIn ? "今日已打卡" : "可以打卡"
        ));
    }
}
