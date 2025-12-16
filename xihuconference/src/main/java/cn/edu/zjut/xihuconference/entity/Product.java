package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;

/**
 * 展商产品表
 */
@Data
@TableName("products")
public class Product implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long exhibitorId;
    private String name;
    private String imageUrl;
    private String summary;
    private String description;
}
