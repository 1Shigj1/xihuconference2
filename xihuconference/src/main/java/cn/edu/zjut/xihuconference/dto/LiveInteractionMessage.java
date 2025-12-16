package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 直播实时互动消息DTO
 */
@Data
public class LiveInteractionMessage {
    /**
     * 消息类型: LIKE(点赞), CHAT(聊天), JOIN(加入), LEAVE(离开)
     */
    private String type;
    
    /**
     * 直播间ID
     */
    private Long liveId;
    
    /**
     * 用户ID (可选,匿名也可以)
     */
    private Long userId;
    
    /**
     * 用户昵称
     */
    private String userName;
    
    /**
     * 聊天消息内容
     */
    private String content;
    
    /**
     * 数量 (例如一次点了10个赞)
     */
    private Integer count;
    
    /**
     * 最新的点赞总数
     */
    private Integer likeCount;
    
    /**
     * 发送时间戳
     */
    private Long timestamp;
}
