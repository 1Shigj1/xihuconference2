package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 评论请求
 */
@Data
public class CommentRequest {
    private Long userId;
    private String targetType; // POST/ACTIVITY/LIVE
    private Long targetId;
    private String content;
    private Long parentId;
}
