package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 消息队列生产者服务
 */
@Slf4j
@Service
public class MessageProducerService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 发送积分消息
     */
    public void sendPointMessage(Long userId, Integer points, String reason) {
        try {
            PointMessage message = new PointMessage(userId, points, reason);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.POINT_EXCHANGE,
                    RabbitMQConfig.POINT_ROUTING_KEY,
                    message
            );
            log.info("发送积分消息成功: userId={}, points={}, reason={}", userId, points, reason);
        } catch (Exception e) {
            log.error("发送积分消息失败", e);
        }
    }

    /**
     * 发送通知消息
     */
    public void sendNotificationMessage(Long userId, String title, String content) {
        try {
            NotificationMessage message = new NotificationMessage(userId, title, content);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("发送通知消息成功: userId={}, title={}", userId, title);
        } catch (Exception e) {
            log.error("发送通知消息失败", e);
        }
    }

    // ========== 消息实体类 ==========

    public static class PointMessage {
        private Long userId;
        private Integer points;
        private String reason;
        private Long timestamp;

        public PointMessage() {
            this.timestamp = System.currentTimeMillis();
        }

        public PointMessage(Long userId, Integer points, String reason) {
            this.userId = userId;
            this.points = points;
            this.reason = reason;
            this.timestamp = System.currentTimeMillis();
        }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Integer getPoints() { return points; }
        public void setPoints(Integer points) { this.points = points; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Long getTimestamp() { return timestamp; }
        public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
    }

    public static class NotificationMessage {
        private Long userId;
        private String title;
        private String content;
        private Long timestamp;

        public NotificationMessage() {
            this.timestamp = System.currentTimeMillis();
        }

        public NotificationMessage(Long userId, String title, String content) {
            this.userId = userId;
            this.title = title;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
        }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Long getTimestamp() { return timestamp; }
        public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
    }
}
