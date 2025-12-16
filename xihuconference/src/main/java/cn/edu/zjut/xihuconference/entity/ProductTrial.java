package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 产品试用申请实体类
 */
@Data
@TableName("product_trials")
public class ProductTrial {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    
    private Long productId;
    
    private String message;
    
    private Integer status; // 0=审核中, 1=通过
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
