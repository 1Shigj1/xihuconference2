package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 日程嘉宾关联实体类
 */
@Data
@TableName("agenda_item_guests")
public class AgendaItemGuest {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    @TableField("item_id")
    private Long itemId;
    
    @TableField("guest_id")
    private Long guestId;
}
