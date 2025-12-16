package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户日程订阅
 */
@Data
@TableName("user_agenda_subscriptions")
public class UserAgendaSubscription implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private Long agendaId;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
