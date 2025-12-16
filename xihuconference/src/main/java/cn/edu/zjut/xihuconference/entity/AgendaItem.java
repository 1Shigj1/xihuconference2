package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 日程细项表
 */
@Data
@TableName("agenda_items")
public class AgendaItem implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long agendaId;
    private String subject;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer sortOrder;
}
