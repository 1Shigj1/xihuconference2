package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 精彩瞬间媒体库实体类
 */
@Data
@TableName("highlight_gallery")
public class HighlightGallery {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    
    private Long agendaId;
    
    private String title;
    
    private String mediaType; // IMAGE/VIDEO
    
    private String mediaUrl;
    
    private String thumbnailUrl;
    
    private String description;
    
    private Boolean isRecommend;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
