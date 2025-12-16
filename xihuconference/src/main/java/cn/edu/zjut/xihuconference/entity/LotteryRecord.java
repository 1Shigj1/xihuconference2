package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 抽奖记录
 */
@Data
@TableName("lottery_records")
public class LotteryRecord implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private Long prizeId;
    private Boolean isWin;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
