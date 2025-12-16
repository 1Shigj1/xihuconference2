package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 奖品表
 */
@Data
@TableName("prizes")
public class Prize implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conferenceId;
    private String name;
    private String imageUrl;
    private Integer value;
    private Integer stock;
    private BigDecimal probability;
}
