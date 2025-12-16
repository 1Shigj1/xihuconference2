package cn.edu.zjut.xihuconference.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket配置类
 * 启用STOMP协议，支持实时互动(点赞)
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册WebSocket端点，前端连接此地址
        // 允许跨域
        registry.addEndpoint("/ws-live")
                .setAllowedOriginPatterns("*")
                .withSockJS(); // 支持SockJS回退机制
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 配置消息代理
        // /topic: 广播消息 (用于实时聊天和点赞)
        registry.enableSimpleBroker("/topic");
        
        // 前端发送消息的前缀
        registry.setApplicationDestinationPrefixes("/app");
        
        // 设置用户目的地前缀 (可选，用于点对点消息)
        registry.setUserDestinationPrefix("/user");
    }
}
