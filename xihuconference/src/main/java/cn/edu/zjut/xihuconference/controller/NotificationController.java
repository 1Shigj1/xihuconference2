package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 消息通知Controller
 */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin
public class NotificationController {
    
    @Autowired
    private NotificationService notificationService;
    
    /**
     * 获取当前用户的通知列表
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getNotifications(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        
        List<Map<String, Object>> notifications = notificationService.getUserNotifications(userId, page, pageSize);
        return Result.success(notifications);
    }
    
    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount(@RequestParam Long userId) {
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        
        Long count = notificationService.getUnreadCount(userId);
        return Result.success(count);
    }
    
    /**
     * 标记单个通知为已读
     */
    @PostMapping("/{id}/read")
    public Result<String> markAsRead(
            @PathVariable Long id, 
            @RequestParam Long userId) {
        
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        
        notificationService.markAsRead(id, userId);
        return Result.success("标记成功");
    }
    
    /**
     * 标记全部为已读
     */
    @PostMapping("/read-all")
    public Result<String> markAllAsRead(@RequestParam Long userId) {
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        
        notificationService.markAllAsRead(userId);
        return Result.success("全部已标记为已读");
    }
}
