package cn.edu.zjut.xihuconference.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;
    
    @Autowired
    private AuthInterceptor authInterceptor;

    /**
     * 配置 RestTemplate Bean
     * 用于调用 SRS API 等外部 HTTP 服务
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 认证拦截器 - 拦截需要登录的接口
        registry.addInterceptor(authInterceptor)
                .addPathPatterns(
                        // 议程订阅/取消订阅
                        "/api/agenda/subscribe",
                        
                        // 社区互动（发帖、转发、点赞、评论）
                        "/api/community/publish",
                        "/api/community/repost",
                        "/api/community/like",
                        "/api/community/comment",
                        
                        // 直播相关（全部需要登录）
                        "/api/live/**",
                        
                        // 活动参与相关
                        "/api/activity/join",
                        "/api/activity/like",
                        "/api/activity/favorite",
                        "/api/activity/comment",
                        "/api/activity/share",
                        "/api/activity/poster",
                        
                        // 资料下载
                        "/api/materials/download/**",
                        
                        // 用户相关
                        "/api/users/**",
                        
                        // 订单相关
                        "/api/orders/**",
                        
                        // 积分相关
                        "/api/points/**",
                        
                        // 抽奖相关
                        "/api/lottery/**"
                )
                .excludePathPatterns(
                        "/api/auth/**",      // 排除认证接口
                        "/swagger-ui/**",    // 排除Swagger
                        "/v3/api-docs/**"
                );
        
        // 限流拦截器
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")  // 拦截所有API请求
                .excludePathPatterns(
                        "/api/auth/**",      // 排除认证接口
                        "/swagger-ui/**",    // 排除Swagger
                        "/v3/api-docs/**"
                );
    }
}
