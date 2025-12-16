package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 订阅操作请求
 */
@Data
public class SubscribeRequest {
    private Long userId;
    private Long agendaId;
    private String action; // subscribe/unsubscribe
}
