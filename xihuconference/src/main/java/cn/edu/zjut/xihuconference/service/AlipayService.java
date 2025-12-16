package cn.edu.zjut.xihuconference.service;

import com.alipay.api.AlipayApiException;

import java.math.BigDecimal;

/**
 * 支付宝支付服务接口
 */
public interface AlipayService {
    
    /**
     * 创建电脑网站支付（PC端）
     * @param orderNo 订单号
     * @param subject 订单标题
     * @param amount 金额
     * @return 支付表单HTML
     */
    String createPCPay(String orderNo, String subject, BigDecimal amount) throws AlipayApiException;
    
    /**
     * 创建手机网站支付（H5）
     * @param orderNo 订单号
     * @param subject 订单标题
     * @param amount 金额
     * @return 支付表单HTML
     */
    String createWapPay(String orderNo, String subject, BigDecimal amount) throws AlipayApiException;
    
    /**
     * 验证支付宝回调签名
     * @param params 回调参数
     * @return 是否验证通过
     */
    boolean verifyNotify(java.util.Map<String, String> params) throws AlipayApiException;
    
    /**
     * 查询订单支付状态
     * @param orderNo 订单号
     * @return 支付状态
     */
    String queryOrderStatus(String orderNo) throws AlipayApiException;
    
    /**
     * 退款
     * @param orderNo 订单号
     * @param refundAmount 退款金额
     * @param refundReason 退款原因
     * @return 是否退款成功
     */
    boolean refund(String orderNo, BigDecimal refundAmount, String refundReason) throws AlipayApiException;
}
