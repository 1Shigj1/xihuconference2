package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 互动操作请求
 */
@Data
public class InteractionRequest {
    private Long userId;
    private String targetType; // NEWS/POST/ACTIVITY/MATERIAL
    private Long targetId;
    private String actionType; // LIKE/SHARE/DOWNLOAD/VIEW
}
