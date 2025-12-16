package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.AlipayService;
import cn.edu.zjut.xihuconference.service.OrderService;
import com.alipay.api.AlipayApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 支付宝支付控制器
 */
@RestController
@RequestMapping("/api/alipay")
@CrossOrigin
public class AlipayController {
    
    @Autowired
    private AlipayService alipayService;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("orderServiceV2")
    private OrderService orderService;
    
    @Autowired
    private ActivityService activityService;
    
    /**
     * 创建支付订单（PC端）
     */
    @PostMapping("/pay/pc")
    public Result<String> createPCPay(@RequestBody Map<String, Object> params) {
        String orderNo = params.get("orderNo").toString();
        
        // 查询订单
        Order order = orderService.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .one();
        
        if (order == null) {
            return Result.error("订单不存在");
        }
        
        if (order.getStatus() == 1) {
            return Result.error("订单已支付");
        }
        
        // 查询活动信息
        Activity activity = activityService.getById(order.getActivityId());
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        try {
            // 创建支付订单
            String payForm = alipayService.createPCPay(
                    orderNo,
                    "西湖论剑-" + activity.getTitle(),
                    order.getAmount()
            );
            
            return Result.success(payForm);
        } catch (AlipayApiException e) {
            return Result.error("创建支付失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建支付订单（移动端H5）
     */
    @PostMapping("/pay/wap")
    public Result<String> createWapPay(@RequestBody Map<String, Object> params) {
        String orderNo = params.get("orderNo").toString();
        
        Order order = orderService.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .one();
        
        if (order == null) {
            return Result.error("订单不存在");
        }
        
        if (order.getStatus() == 1) {
            return Result.error("订单已支付");
        }
        
        Activity activity = activityService.getById(order.getActivityId());
        if (activity == null) {
            return Result.error("活动不存在");
        }
        
        try {
            String payForm = alipayService.createWapPay(
                    orderNo,
                    "西湖论剑-" + activity.getTitle(),
                    order.getAmount()
            );
            
            return Result.success(payForm);
        } catch (AlipayApiException e) {
            return Result.error("创建支付失败: " + e.getMessage());
        }
    }
    
    /**
     * 支付宝异步通知
     */
    @PostMapping("/notify")
    public String alipayNotify(HttpServletRequest request) {
        try {
            // 获取支付宝回调参数
            Map<String, String> params = new HashMap<>();
            Map<String, String[]> requestParams = request.getParameterMap();
            
            for (String name : requestParams.keySet()) {
                String[] values = requestParams.get(name);
                String valueStr = "";
                for (int i = 0; i < values.length; i++) {
                    valueStr = (i == values.length - 1) ? valueStr + values[i]
                            : valueStr + values[i] + ",";
                }
                params.put(name, valueStr);
            }
            
            // 验证签名
            boolean signVerified = alipayService.verifyNotify(params);
            
            if (signVerified) {
                // 商户订单号
                String orderNo = params.get("out_trade_no");
                // 支付宝交易号
                String tradeNo = params.get("trade_no");
                // 交易状态
                String tradeStatus = params.get("trade_status");
                
                // 交易成功
                if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
                    // 更新订单状态
                    orderService.payOrder(orderNo);
                    
                    System.out.println("支付成功: 订单号=" + orderNo + ", 支付宝交易号=" + tradeNo);
                }
                
                return "success"; // 返回success给支付宝
            } else {
                System.err.println("支付宝回调签名验证失败");
                return "fail";
            }
        } catch (Exception e) {
            System.err.println("处理支付宝回调异常: " + e.getMessage());
            return "fail";
        }
    }
    
    /**
     * 支付宝同步跳转
     */
    @GetMapping("/return")
    public String alipayReturn(HttpServletRequest request) {
        try {
            // 获取支付宝回调参数
            Map<String, String> params = new HashMap<>();
            Map<String, String[]> requestParams = request.getParameterMap();
            
            for (String name : requestParams.keySet()) {
                String[] values = requestParams.get(name);
                String valueStr = "";
                for (int i = 0; i < values.length; i++) {
                    valueStr = (i == values.length - 1) ? valueStr + values[i]
                            : valueStr + values[i] + ",";
                }
                params.put(name, valueStr);
            }
            
            // 验证签名
            boolean signVerified = alipayService.verifyNotify(params);
            
            if (signVerified) {
                String orderNo = params.get("out_trade_no");
                String tradeNo = params.get("trade_no");
                
                // 更新订单状态（防止异步通知未到达，本地开发环境必须）
                try {
                    boolean updateSuccess = orderService.payOrder(orderNo);
                    if (!updateSuccess) {
                        throw new RuntimeException("订单状态更新失败(数据库更新返回false)");
                    }
                    
                    // 跳转到支付成功页面（前端页面）
                    // 注意：Vue路由使用Hash模式时需要加 #
                    return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>支付成功</title></head>"
                            + "<body><h1>支付成功！</h1>"
                            + "<p>订单号: " + orderNo + "</p>"
                            + "<p>支付宝交易号: " + tradeNo + "</p>"
                            + "<p>3秒后自动跳转到个人中心...</p>"
                            + "<script>setTimeout(function(){ window.location.href='http://localhost:5173/#/profile'; }, 3000);</script>"
                            + "</body></html>";
                } catch (Exception e) {
                    System.err.println("同步回调更新订单状态失败: " + e.getMessage());
                    e.printStackTrace();
                    
                    return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>支付后处理异常</title></head>"
                            + "<body><h1>支付已完成，但订单状态更新失败</h1>"
                            + "<p>订单号: " + orderNo + "</p>"
                            + "<p>错误信息: " + e.getMessage() + "</p>"
                            + "<p>请手动联系管理员处理。</p>"
                            + "</body></html>";
                }
            } else {
                return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>支付失败</title></head>"
                        + "<body><h1>签名验证失败</h1></body></html>";
            }
        } catch (Exception e) {
            return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>支付异常</title></head>"
                    + "<body><h1>处理异常: " + e.getMessage() + "</h1></body></html>";
        }
    }
    
    /**
     * 查询订单支付状态
     */
    @GetMapping("/query/{orderNo}")
    public Result<String> queryOrderStatus(@PathVariable String orderNo) {
        try {
            String status = alipayService.queryOrderStatus(orderNo);
            return Result.success(status);
        } catch (AlipayApiException e) {
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 退款接口
     */
    @PostMapping("/refund")
    public Result<String> refund(@RequestBody Map<String, Object> params) {
        String orderNo = params.get("orderNo").toString();
        String refundReason = params.getOrDefault("refundReason", "用户申请退款").toString();
        
        // 查询订单
        Order order = orderService.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .one();
        
        if (order == null) {
            return Result.error("订单不存在");
        }
        
        if (order.getStatus() != 1) {
            return Result.error("只有已支付的订单才能退款");
        }
        
        try {
            // 调用支付宝退款接口（全额退款）
            boolean success = alipayService.refund(orderNo, order.getAmount(), refundReason);
            
            if (success) {
                // 更新订单状态为已退款(4)
                orderService.lambdaUpdate()
                        .eq(Order::getOrderNo, orderNo)
                        .set(Order::getStatus, 4)
                        .update();
                
                return Result.success("退款成功");
            } else {
                return Result.error("退款失败");
            }
        } catch (AlipayApiException e) {
            return Result.error("退款失败: " + e.getMessage());
        }
    }
}