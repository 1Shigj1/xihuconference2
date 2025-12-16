package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 首页Controller
 */
@RestController
public class IndexController {
    
    /**
     * 根路径欢迎页面
     */
    @GetMapping("/")
    public Result<Map<String, Object>> index() {
        Map<String, Object> data = new HashMap<>();
        data.put("project", "西湖论剑数字安全大会后端系统");
        data.put("version", "1.0.0");
        data.put("status", "运行中");
        data.put("time", LocalDateTime.now());
        data.put("apiDoc", "请访问 /api/ 查看接口文档");
        data.put("healthCheck", "GET /api/test/health");
        
        return Result.success(data);
    }
    
    /**
     * API根路径
     */
    @GetMapping("/api")
    public Result<Map<String, Object>> apiIndex() {
        Map<String, Object> data = new HashMap<>();
        data.put("message", "欢迎使用西湖论剑数字安全大会API");
        data.put("version", "v1.0");
        data.put("modules", new String[]{
            "认证授权: /api/auth",
            "大会管理: /api/conference",
            "用户管理: /api/user",
            "议程管理: /api/agenda",
            "活动管理: /api/activity",
            "新闻资讯: /api/news",
            "社区互动: /api/community",
            "展商产品: /api/exhibitor",
            "订单管理: /api/order",
            "直播回放: /api/live",
            "参会指南: /api/guide",
            "场馆管理: /api/venue",
            "健康检查: /api/test/health"
        });
        
        return Result.success(data);
    }
}
