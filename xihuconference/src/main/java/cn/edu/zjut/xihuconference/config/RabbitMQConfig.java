package cn.edu.zjut.xihuconference.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ消息队列配置
 */
@Configuration
public class RabbitMQConfig {

    // ========== 活动报名相关队列 ==========
    public static final String ACTIVITY_JOIN_QUEUE = "activity.join.queue";
    public static final String ACTIVITY_JOIN_EXCHANGE = "activity.join.exchange";
    public static final String ACTIVITY_JOIN_ROUTING_KEY = "activity.join";
    
    // ========== 订单支付相关队列 ==========
    public static final String ORDER_PAY_QUEUE = "order.pay.queue";
    public static final String ORDER_PAY_EXCHANGE = "order.pay.exchange";
    public static final String ORDER_PAY_ROUTING_KEY = "order.pay";
    
    // ========== 积分相关队列 ==========
    public static final String POINT_QUEUE = "point.queue";
    public static final String POINT_EXCHANGE = "point.exchange";
    public static final String POINT_ROUTING_KEY = "point.add";
    
    // ========== 通知相关队列 ==========
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String NOTIFICATION_EXCHANGE = "notification.exchange";
    public static final String NOTIFICATION_ROUTING_KEY = "notification.send";
    
    // ========== 直播统计相关队列 ==========
    public static final String LIVE_STAT_QUEUE = "live.stat.queue";
    public static final String LIVE_STAT_EXCHANGE = "live.stat.exchange";
    public static final String LIVE_STAT_ROUTING_KEY = "live.stat";
    
    // ========== 死信队列 ==========
    public static final String DEAD_LETTER_EXCHANGE = "dead.letter.exchange";
    public static final String DEAD_LETTER_QUEUE = "dead.letter.queue";
    public static final String DEAD_LETTER_ROUTING_KEY = "dead.letter";

    /**
     * JSON消息转换器
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * 配置RabbitTemplate
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        
        // 消息发送到交换机确认机制
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                System.err.println("消息发送到交换机失败: " + cause);
            }
        });
        
        // 消息发送到队列确认机制
        template.setReturnsCallback(returned -> {
            System.err.println("消息发送到队列失败: " + returned.getMessage());
        });
        
        return template;
    }

    /**
     * 配置监听器容器工厂
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setConcurrentConsumers(3); // 并发消费者数量
        factory.setMaxConcurrentConsumers(10); // 最大并发消费者数量
        factory.setPrefetchCount(1); // 每次取1条消息
        return factory;
    }

    // ========== 活动报名队列配置 ==========
    
    @Bean
    public Queue activityJoinQueue() {
        return QueueBuilder.durable(ACTIVITY_JOIN_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange activityJoinExchange() {
        return new DirectExchange(ACTIVITY_JOIN_EXCHANGE);
    }

    @Bean
    public Binding activityJoinBinding() {
        return BindingBuilder.bind(activityJoinQueue()).to(activityJoinExchange()).with(ACTIVITY_JOIN_ROUTING_KEY);
    }

    // ========== 订单支付队列配置 ==========
    
    @Bean
    public Queue orderPayQueue() {
        return QueueBuilder.durable(ORDER_PAY_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange orderPayExchange() {
        return new DirectExchange(ORDER_PAY_EXCHANGE);
    }

    @Bean
    public Binding orderPayBinding() {
        return BindingBuilder.bind(orderPayQueue()).to(orderPayExchange()).with(ORDER_PAY_ROUTING_KEY);
    }

    // ========== 通知队列配置 ==========
    
    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange notificationExchange() {
        return new DirectExchange(NOTIFICATION_EXCHANGE);
    }

    @Bean
    public Binding notificationBinding() {
        return BindingBuilder.bind(notificationQueue()).to(notificationExchange()).with(NOTIFICATION_ROUTING_KEY);
    }

    // ========== 积分队列配置 (修复缺失的定义) ==========

    @Bean
    public Queue pointQueue() {
        // 定义积分队列
        return QueueBuilder.durable(POINT_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange pointExchange() {
        // 定义积分交换机
        return new DirectExchange(POINT_EXCHANGE);
    }

    @Bean
    public Binding pointBinding() {
        // 将队列绑定到交换机
        return BindingBuilder.bind(pointQueue()).to(pointExchange()).with(POINT_ROUTING_KEY);
    }

    // ========== 直播统计队列配置 ==========
    
    @Bean
    public Queue liveStatQueue() {
        return QueueBuilder.durable(LIVE_STAT_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange liveStatExchange() {
        return new DirectExchange(LIVE_STAT_EXCHANGE);
    }

    @Bean
    public Binding liveStatBinding() {
        return BindingBuilder.bind(liveStatQueue()).to(liveStatExchange()).with(LIVE_STAT_ROUTING_KEY);
    }

    // ========== 死信队列配置 ==========
    
    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(DEAD_LETTER_ROUTING_KEY);
    }
}
