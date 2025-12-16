package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 海报生成请求
 */
@Data
public class PosterRequest {
    private String targetType;     // 目标类型: ACTIVITY/LIVE
    private Long targetId;         // 目标ID
    private Long userId;           // 用户ID（可选，用于个性化海报）
}
