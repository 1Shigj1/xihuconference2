package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 互动记录表
 */
@Data
@TableName("interaction_logs")
public class InteractionLog implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private String targetType;
    private Long targetId;
    private String actionType;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
