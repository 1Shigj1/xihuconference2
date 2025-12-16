package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 转发请求
 */
@Data
public class ShareRequest {
    private Long userId;           // 用户ID
    private Long conferenceId;     // 大会ID
    private String targetType;     // 目标类型: ACTIVITY/LIVE
    private Long targetId;         // 目标ID
    private String content;        // 转发语（可选）
    private Long topicId;          // 关联话题ID（可选）
}
