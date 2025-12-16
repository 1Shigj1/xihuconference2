package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 社区帖子
 */
@Data
@TableName("posts")
public class Post implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private Long userId;
    private String title;
    private Long topicId;
    private String content;
    private String images;
    private Boolean isRepost;
    private String refType;
    private Long refId;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
