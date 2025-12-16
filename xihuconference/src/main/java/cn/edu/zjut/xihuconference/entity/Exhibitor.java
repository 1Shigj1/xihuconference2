package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 展商表
 */
@Data
@TableName("exhibitors")
public class Exhibitor implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private String name;
    private String logoUrl;
    private String videoUrl;
    private String introArticle;
    private String boothLocation;
}
