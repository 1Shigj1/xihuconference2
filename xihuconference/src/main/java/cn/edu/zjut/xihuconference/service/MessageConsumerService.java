package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 消息队列消费者服务
 */
@Slf4j
@Service
public class MessageConsumerService {

    @Autowired
    private PointService pointService;

    /**
     * 消费积分消息
     */
    @RabbitListener(queues = RabbitMQConfig.POINT_QUEUE)
    public void consumePointMessage(MessageProducerService.PointMessage message, 
                                   Message amqpMessage, 
                                   Channel channel) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        try {
            log.info("收到积分消息: userId={}, points={}, reason={}", 
                    message.getUserId(), message.getPoints(), message.getReason());
            
            // 处理积分逻辑（changeType=3表示其他类型）
            pointService.addPoints(message.getUserId(), 3, message.getPoints(), message.getReason());
            
            // 手动确认消息
            channel.basicAck(deliveryTag, false);
            log.info("积分消息处理成功");
            
        } catch (Exception e) {
            log.error("积分消息处理失败", e);
            try {
                // 消息处理失败，重新入队
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("消息重新入队失败", ex);
            }
        }
    }

    /**
     * 消费通知消息
     */
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consumeNotificationMessage(MessageProducerService.NotificationMessage message, 
                                          Message amqpMessage, 
                                          Channel channel) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        try {
            log.info("收到通知消息: userId={}, title={}", 
                    message.getUserId(), message.getTitle());
            
            // TODO: 处理通知逻辑（发送站内信、推送等）
            // 这里可以集成 WebSocket 推送、邮件发送等
            
            // 手动确认消息
            channel.basicAck(deliveryTag, false);
            log.info("通知消息处理成功");
            
        } catch (Exception e) {
            log.error("通知消息处理失败", e);
            try {
                // 消息处理失败，重新入队
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("消息重新入队失败", ex);
            }
        }
    }

    /**
     * 消费死信队列消息（处理失败的消息）
     */
    @RabbitListener(queues = RabbitMQConfig.DEAD_LETTER_QUEUE)
    public void consumeDeadLetterMessage(Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            log.error("收到死信消息: {}", new String(message.getBody()));
            
            // TODO: 记录失败消息，通知管理员等
            
            // 确认消息
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("死信消息处理失败", e);
        }
    }
}
