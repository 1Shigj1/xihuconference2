package cn.edu.zjut.xihuconference.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 手机号登录请求
 */
@Schema(description = "手机号登录请求")
@Data
public class PhoneLoginRequest {
    
    @Schema(description = "用户名或手机号", required = true)
    private String username;
    
    @Schema(description = "密码", required = true)
    private String password;
}
