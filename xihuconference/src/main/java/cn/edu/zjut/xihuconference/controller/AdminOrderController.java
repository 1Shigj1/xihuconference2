package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.service.OrderService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理员订单管理Controller
 */
@RestController
@RequestMapping("/api/admin/order")
@CrossOrigin
public class AdminOrderController {

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("orderServiceV2")
    private OrderService orderService;

    /**
     * 分页查询订单
     */
    @GetMapping("/list")
    public Result<IPage<Order>> listOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) Integer status) {
        
        Page<Order> pageParam = new Page<>(page, size);
        IPage<Order> result = orderService.lambdaQuery()
                .eq(status != null, Order::getStatus, status)
                .like(orderNo != null && !orderNo.isEmpty(), Order::getOrderNo, orderNo)
                .orderByDesc(Order::getCreateTime)
                .page(pageParam);
        
        return Result.success(result);
    }

    /**
     * 审核退款
     */
    @PostMapping("/audit/refund")
    public Result<String> auditRefund(@RequestBody Map<String, Object> params) {
        String orderNo = (String) params.get("orderNo");
        Boolean approved = (Boolean) params.get("approved");
        String rejectReason = (String) params.get("rejectReason");
        
        if (orderNo == null || approved == null) {
            return Result.error("参数不完整");
        }
        
        try {
            orderService.auditRefund(orderNo, approved, rejectReason);
            return Result.success("审核处理完成");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}