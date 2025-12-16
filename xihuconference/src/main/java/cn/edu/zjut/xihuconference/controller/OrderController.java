package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 订单Controller
 */
@RestController
@RequestMapping("/api/order")
@CrossOrigin
public class OrderController {

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("orderServiceV2")
    private OrderService orderService;
    
    @Autowired
    private ActivityService activityService;

    /**
     * 创建订单
     */
    @PostMapping("/create")
    public Result<Order> createOrder(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        Long activityId = Long.valueOf(params.get("activityId").toString());
        
        // 查询活动信息
        Activity activity = activityService.getById(activityId);
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        if (!activity.getIsPaid()) {
            return Result.error("该活动为免费活动,无需创建订单");
        }
        
        // 创建订单
        Order order = orderService.createOrder(
                userId, 
                activityId, 
                activity.getConferenceId(), 
                activity.getPrice());
        
        return Result.success(order);
    }

    /**
     * 支付订单(模拟支付回调) - 已废弃，请使用 /api/alipay/pay/pc 或 /api/alipay/pay/wap
     * @deprecated 使用真实支付宝支付
     */
    @Deprecated
    @PostMapping("/pay")
    public Result<String> payOrder(@RequestBody Map<String, String> params) {
        String orderNo = params.get("orderNo");
        
        if (orderNo == null || orderNo.isEmpty()) {
            return Result.error("订单号不能为空");
        }
        
        try {
            boolean success = orderService.payOrder(orderNo);
            return success ? Result.success("支付成功") : Result.error("支付失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取用户订单列表
     */
    @GetMapping("/my")
    public Result<List<Order>> getMyOrders(@RequestParam Long userId) {
        List<Order> orders = orderService.lambdaQuery()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreateTime)
                .list();
        return Result.success(orders);
    }

    /**
     * 查询订单详情
     */
    @GetMapping("/{orderNo}")
    public Result<Order> getOrder(@PathVariable String orderNo) {
        Order order = orderService.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .one();
        
        if (order == null) {
            return Result.error("订单不存在");
        }
        
        return Result.success(order);
    }

   
    /**
     * 申请退款
     */
    @PostMapping("/refund")
    public Result<String> requestRefund(@RequestBody Map<String, String> params) {
        String orderNo = params.get("orderNo");
        String reason = params.get("reason");
        
        if (orderNo == null || reason == null) {
            return Result.error("参数不完整");
        }
        
        try {
            String result = orderService.requestRefund(orderNo, reason);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    

    /**
     * 取消订单（通过订单ID）
     */
    @PutMapping("/{orderId}/cancel")
    public Result<String> cancelOrderById(@PathVariable Long orderId) {
        Order order = orderService.getById(orderId);
        
        if (order == null) {
            return Result.error("订单不存在");
        }
        
        if (order.getStatus() == 1) {
            return Result.error("订单已支付，无法取消");
        }
        
        if (order.getStatus() == 2) {
            return Result.error("订单已取消");
        }
        
        // 更新订单状态为已取消
        order.setStatus(2);
        boolean success = orderService.updateById(order);
        
        return success ? Result.success("订单取消成功") : Result.error("订单取消失败");
    }
}
