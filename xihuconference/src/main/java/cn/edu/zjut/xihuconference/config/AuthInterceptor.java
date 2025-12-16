package cn.edu.zjut.xihuconference.config;

import cn.edu.zjut.xihuconference.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证拦截器
 * 
 * 拦截需要登录才能访问的接口
 * 未登录用户只能查看部分内容，不能进行互动操作
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return true;
        }
        
        // 获取token
        String token = request.getHeader("Authorization");
        
        // 如果没有token，说明未登录
        if (token == null || token.isEmpty()) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            Result<Void> result = Result.error(401, "请先登录");
            response.getWriter().write(objectMapper.writeValueAsString(result));
            log.warn("未登录访问受限接口: {}", request.getRequestURI());
            return false;
        }
        
        // 简单验证token格式（实际项目应该验证JWT）
        if (!token.startsWith("TOKEN_")) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            Result<Void> result = Result.error(401, "无效的token");
            response.getWriter().write(objectMapper.writeValueAsString(result));
            log.warn("无效token访问受限接口: {}", request.getRequestURI());
            return false;
        }
        
        // 将token存入request，后续controller可以使用
        request.setAttribute("token", token);
        
        return true;
    }
}
