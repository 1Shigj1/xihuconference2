package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;

/**
 * 社区话题
 */
@Data
@TableName("topics")
public class Topic implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private String title;
    private Integer viewCount;
    
    // 非数据库字段
    @TableField(exist = false)
    private Integer heat; // 热度（管理功能）
    
    @TableField(exist = false)
    private Integer useCount; // 使用次数（管理功能）
}
