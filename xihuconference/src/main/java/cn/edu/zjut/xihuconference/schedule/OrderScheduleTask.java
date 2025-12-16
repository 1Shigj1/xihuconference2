package cn.edu.zjut.xihuconference.schedule;

import cn.edu.zjut.xihuconference.service.impl.OrderServiceImplV2;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单定时任务
 */
@Slf4j
@Component
public class OrderScheduleTask {
    
    @Autowired
    private OrderServiceImplV2 orderService;
    
    /**
     * 每5分钟执行一次：取消超时未支付订单
     * cron表达式：秒 分 时 日 月 周
     * 0 0/5 * * * ? 表示每5分钟的第0秒执行
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void cancelExpiredOrders() {
        log.info("开始执行定时任务：取消超时订单");
        try {
            orderService.cancelExpiredOrders();
            log.info("定时任务执行完成：取消超时订单");
        } catch (Exception e) {
            log.error("定时任务执行失败：取消超时订单", e);
        }
    }

    /**
     * 每2分钟执行一次：重试自动退款失败的订单
     */
    @Scheduled(cron = "0 0/2 * * * ?")
    public void retryAutoRefunds() {
        log.info("开始执行定时任务：重试自动退款");
        try {
            orderService.retryAutoRefunds();
            log.info("定时任务执行完成：重试自动退款");
        } catch (Exception e) {
            log.error("定时任务执行失败：重试自动退款", e);
        }
    }
}
