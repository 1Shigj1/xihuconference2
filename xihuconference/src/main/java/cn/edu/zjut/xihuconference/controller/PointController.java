package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.PointLog;
import cn.edu.zjut.xihuconference.service.PointService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 积分管理Controller
 */
@RestController
@RequestMapping("/api/points")
@CrossOrigin
public class PointController {
    
    @Autowired
    private PointService pointService;
    
    /**
     * 获取用户积分余额
     */
    @GetMapping("/balance/{userId}")
    public Result<Integer> getBalance(@PathVariable Long userId) {
        Integer balance = pointService.getUserPoints(userId);
        return Result.success(balance);
    }
    
    /**
     * 获取用户积分流水
     */
    @GetMapping("/logs")
    public Result<Page<PointLog>> getLogs(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<PointLog> logs = pointService.getUserPointLogs(userId, current, size);
        return Result.success(logs);
    }
    
    /**
     * 每日签到
     */
    @PostMapping("/checkin")
    public Result<String> checkIn(@RequestParam Long userId) {
        boolean success = pointService.dailyCheckIn(userId);
        if (success) {
            return Result.success("签到成功，获得10积分！");
        }
        return Result.error("今天已经签到过了");
    }
    
    /**
     * 获取用户积分统计
     */
    @GetMapping("/stats/{userId}")
    public Result<Map<String, Object>> getStats(@PathVariable Long userId) {
        Integer balance = pointService.getUserPoints(userId);
        
        // 统计今日获得积分
        long todayPoints = pointService.lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .ge(PointLog::getCreateTime, java.time.LocalDate.now().atStartOfDay())
                .list()
                .stream()
                .mapToInt(PointLog::getAmount)
                .filter(amount -> amount > 0)
                .sum();
        
        // 统计累计获得积分
        long totalEarned = pointService.lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .list()
                .stream()
                .mapToInt(PointLog::getAmount)
                .filter(amount -> amount > 0)
                .sum();
        
        // 统计累计消费积分
        long totalSpent = pointService.lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .list()
                .stream()
                .mapToInt(PointLog::getAmount)
                .filter(amount -> amount < 0)
                .map(Math::abs)
                .sum();
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("balance", balance);
        stats.put("todayEarned", todayPoints);
        stats.put("totalEarned", totalEarned);
        stats.put("totalSpent", totalSpent);
        
        return Result.success(stats);
    }
}
