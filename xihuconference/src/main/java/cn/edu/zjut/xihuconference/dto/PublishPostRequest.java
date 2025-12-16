package cn.edu.zjut.xihuconference.dto;

import lombok.Data;
import java.util.List;

/**
 * 发布帖子请求
 */
@Data
public class PublishPostRequest {
    private Long userId;
    private Long conferenceId;
    private String title;
    private String content;
    private List<String> images;
    private Long topicId;
    private String refType; // NEWS/ACTIVITY/LIVE
    private Long refId;
}
