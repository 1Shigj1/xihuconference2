package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.config.AlipayConfig;
import cn.edu.zjut.xihuconference.service.AlipayService;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.domain.*;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.*;
import com.alipay.api.response.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 支付宝支付服务实现类
 */
@Service
public class AlipayServiceImpl implements AlipayService {
    
    @Autowired
    private AlipayClient alipayClient;
    
    @Autowired
    private AlipayConfig alipayConfig;
    
    @Override
    public String createPCPay(String orderNo, String subject, BigDecimal amount) throws AlipayApiException {
        // 创建API对应的request类
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        
        // 设置异步通知地址
        request.setNotifyUrl(alipayConfig.getNotifyUrl());
        
        // 设置同步跳转地址
        request.setReturnUrl(alipayConfig.getReturnUrl());
        
        // 设置业务参数
        AlipayTradePagePayModel model = new AlipayTradePagePayModel();
        model.setOutTradeNo(orderNo);              // 商户订单号
        model.setSubject(subject);                  // 订单标题
        model.setTotalAmount(amount.toString());    // 订单金额
        model.setProductCode("FAST_INSTANT_TRADE_PAY"); // 产品码
        model.setTimeoutExpress("30m");            // 订单30分钟超时
        
        request.setBizModel(model);
        
        // 调用SDK生成表单
        AlipayTradePagePayResponse response = alipayClient.pageExecute(request);
        
        if (response.isSuccess()) {
            return response.getBody(); // 返回支付表单HTML
        } else {
            throw new AlipayApiException("创建支付订单失败: " + response.getSubMsg());
        }
    }
    
    @Override
    public String createWapPay(String orderNo, String subject, BigDecimal amount) throws AlipayApiException {
        // 创建手机网站支付请求
        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        
        request.setNotifyUrl(alipayConfig.getNotifyUrl());
        request.setReturnUrl(alipayConfig.getReturnUrl());
        
        AlipayTradeWapPayModel model = new AlipayTradeWapPayModel();
        model.setOutTradeNo(orderNo);
        model.setSubject(subject);
        model.setTotalAmount(amount.toString());
        model.setProductCode("QUICK_WAP_WAY");
        model.setTimeoutExpress("30m");
        
        request.setBizModel(model);
        
        AlipayTradeWapPayResponse response = alipayClient.pageExecute(request);
        
        if (response.isSuccess()) {
            return response.getBody();
        } else {
            throw new AlipayApiException("创建手机支付订单失败: " + response.getSubMsg());
        }
    }
    
    @Override
    public boolean verifyNotify(Map<String, String> params) throws AlipayApiException {
        // 验证签名
        return AlipaySignature.rsaCheckV1(
                params,
                alipayConfig.getPublicKey(),
                alipayConfig.getCharset(),
                alipayConfig.getSignType()
        );
    }
    
    @Override
    public String queryOrderStatus(String orderNo) throws AlipayApiException {
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        
        AlipayTradeQueryModel model = new AlipayTradeQueryModel();
        model.setOutTradeNo(orderNo);
        
        request.setBizModel(model);
        
        AlipayTradeQueryResponse response = alipayClient.execute(request);
        
        if (response.isSuccess()) {
            return response.getTradeStatus(); // 返回交易状态
        } else {
            throw new AlipayApiException("查询订单失败: " + response.getSubMsg());
        }
    }
    
    @Override
    public boolean refund(String orderNo, BigDecimal refundAmount, String refundReason) throws AlipayApiException {
        AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
        
        AlipayTradeRefundModel model = new AlipayTradeRefundModel();
        model.setOutTradeNo(orderNo);
        model.setRefundAmount(refundAmount.toPlainString());
        model.setRefundReason(refundReason);
        // 标识一次退款请求，保证唯一性
        model.setOutRequestNo(orderNo + "_" + System.currentTimeMillis());
        
        request.setBizModel(model);
        
        AlipayTradeRefundResponse response = alipayClient.execute(request);
        
        if (response.isSuccess()) {
            return true;
        } else {
            String errorMsg = String.format("Code: %s, Msg: %s, SubCode: %s, SubMsg: %s",
                    response.getCode(), response.getMsg(), response.getSubCode(), response.getSubMsg());
            throw new AlipayApiException("支付宝退款失败: " + errorMsg);
        }
    }
}
