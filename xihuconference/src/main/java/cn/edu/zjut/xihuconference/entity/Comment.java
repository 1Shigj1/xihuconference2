package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评论表
 */
@Data
@TableName("comments")
public class Comment implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private String targetType;
    private Long targetId;
    private String content;
    private Long parentId;
    
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String userNickname;

    @TableField(exist = false)
    private String userAvatar;

    @TableField(exist = false)
    private java.util.List<Comment> replies;

    @TableField(exist = false)
    private String replyToUser;
    
    @TableField(exist = false)
    private Integer likes;
    
    @TableField(exist = false)
    private Boolean isLiked;
}
