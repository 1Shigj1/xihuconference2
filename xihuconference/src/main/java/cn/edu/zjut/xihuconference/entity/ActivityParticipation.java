package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 活动参与记录
 */
@Data
@TableName("activity_participations")
public class ActivityParticipation implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private Long activityId;
    private String sourceType;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
