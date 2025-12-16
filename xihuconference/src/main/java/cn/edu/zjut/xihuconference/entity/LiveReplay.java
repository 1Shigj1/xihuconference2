package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 直播回放实体类
 */
@Data
@TableName("live_replays")
public class LiveReplay {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    
    private Long agendaId;
    
    private String title;
    
    private String coverImg;

    private String pushUrl;
    
    private String videoUrl;

    
    private Integer status; // 0=预告, 1=直播中, 2=回放
    
    private Integer viewCount;
    
    private Integer likeCount;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    private LocalDateTime startTime;
    
    private LocalDateTime endTime;
}
