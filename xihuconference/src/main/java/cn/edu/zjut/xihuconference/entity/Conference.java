package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 大会届次主表
 */
@Data
@TableName("sys_conferences")
public class Conference implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Integer year;
    private String name;
    private String theme;
    private String posterUrl;
    private String promoVideoUrl;
    private String domainKey;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
