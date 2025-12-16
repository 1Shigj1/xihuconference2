package cn.edu.zjut.xihuconference.config;

import cn.edu.zjut.xihuconference.util.RedisUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

/**
 * 限流拦截器
 * 
 * 防止接口被恶意刷调用
 * 基于Redis实现滑动窗口限流
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    @Autowired
    private RedisUtil redisUtil;

    private static final String RATE_LIMIT_KEY_PREFIX = "rate:limit:";
    
    // 限流规则：每个用户每分钟最多请求次数
    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    
    // 核心接口限流更严格
    private static final int MAX_REQUESTS_FOR_IMPORTANT_API = 10;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return true;
        }
        
        String uri = request.getRequestURI();
        String userId = request.getParameter("userId");
        
        // 如果没有userId，使用IP地址
        if (userId == null || userId.isEmpty()) {
            userId = getClientIp(request);
        }
        
        // 针对重要接口进行限流
        if (isImportantApi(uri)) {
            if (!checkRateLimit(userId, uri, MAX_REQUESTS_FOR_IMPORTANT_API)) {
                response.setStatus(429); // Too Many Requests
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\"}");
                log.warn("限流触发: userId={}, uri={}", userId, uri);
                return false;
            }
        }
        
        return true;
    }

    /**
     * 检查是否超过限流
     * 
     * @param userId 用户ID
     * @param uri 接口URI
     * @param maxRequests 最大请求次数
     * @return 是否允许访问
     */
    private boolean checkRateLimit(String userId, String uri, int maxRequests) {
        String key = RATE_LIMIT_KEY_PREFIX + userId + ":" + uri;
        
        // 获取当前请求次数
        Object countObj = redisUtil.get(key);
        Long count = countObj != null ? Long.parseLong(countObj.toString()) : 0L;
        
        if (count >= maxRequests) {
            return false;
        }
        
        // 递增计数
        redisUtil.increment(key);
        
        // 如果是第一次请求，设置过期时间
        if (count == 0) {
            redisUtil.expire(key, 1, TimeUnit.MINUTES);
        }
        
        return true;
    }

    /**
     * 判断是否为重要接口
     */
    private boolean isImportantApi(String uri) {
        return uri.contains("/join") ||      // 活动报名
               uri.contains("/create") ||     // 创建订单
               uri.contains("/pay") ||        // 支付
               uri.contains("/draw") ||       // 抽奖
               uri.contains("/vote");         // 投票
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
