package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资料文件实体类
 */
@Data
@TableName("materials")
public class Material {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    @TableField("conference_id")
    private Long conferenceId;
    
    @TableField("title")
    private String title;
    
    @TableField("cover_img")
    private String coverImg;
    
    @TableField("file_url")
    private String fileUrl;
    
    @TableField("file_type")
    private String fileType;
    
    @TableField("download_count")
    private Integer downloadCount;
    
    @TableField("create_time")
    private LocalDateTime createTime;
}
