package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 大会议程表
 */
@Data
@TableName("conference_agendas")
public class ConferenceAgenda implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private Long venueId;
    private String title;
    private String tags;
    private String location;
    private LocalDate agendaDate;
    private LocalTime startTime;
    private LocalTime endTime;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
