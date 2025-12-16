package cn.edu.zjut.xihuconference.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户表
 */
@Schema(description = "用户实体")
@Data
@TableName("users")
public class User implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "用户ID")
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @Schema(description = "微信OpenID")
    private String openid;
    
    @Schema(description = "密码(加密存储)")
    private String password;
    
    @Schema(description = "昵称")
    private String nickname;
    
    @Schema(description = "头像URL")
    private String avatarUrl;
    
    @Schema(description = "手机号")
    private String phone;
    
    @Schema(description = "真实姓名")
    private String realName;
    
    @Schema(description = "公司")
    private String company;
    
    @Schema(description = "部门")
    private String department;
    
    @Schema(description = "职位")
    private String position;
    
    @Schema(description = "邮箱")
    private String email;
    
    @Schema(description = "收货地址")
    private String shippingAddress;
    
    @Schema(description = "人脸识别图片URL")
    private String faceImgUrl;
    
    @Schema(description = "角色类型(0=管理员, 1=用户(默认), 2=展商)")
    private Integer roleType;
    
    @Schema(description = "积分余额")
    private Integer pointsBalance;
    
    @Schema(description = "状态(0=禁用, 1=正常, 2=冻结)")
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
