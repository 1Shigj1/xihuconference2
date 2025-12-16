package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Order;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 订单Service接口
 */
public interface OrderService extends IService<Order> {
    
    /**
     * 创建订单
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param conferenceId 大会ID
     * @param amount 金额
     * @return 订单对象
     */
    Order createOrder(Long userId, Long activityId, Long conferenceId, java.math.BigDecimal amount);
    
    /**
     * 支付订单(模拟)
     * @param orderNo 订单号
     * @return 是否成功
     */
    boolean payOrder(String orderNo);
    
    /**
     * 申请退款
     * @param orderNo 订单号
     * @param reason 原因
     * @return 结果描述
     */
    String requestRefund(String orderNo, String reason);

    /**
     * 审核退款
     * @param orderNo 订单号
     * @param approved 是否通过
     * @param rejectReason 拒绝原因（如果拒绝）
     */
    void auditRefund(String orderNo, boolean approved, String rejectReason);

    /**
     * 取消超时订单
     */
    void cancelExpiredOrders();

    /**
     * 重试自动退款失败的订单
     */
    void retryAutoRefunds();
}
