package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 参会指南
 */
@Data
@TableName("conference_guides")
public class ConferenceGuide implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private Long venueId;
    private String moduleName;
    private String title;
    private String content;
    private Integer sortOrder;
}
