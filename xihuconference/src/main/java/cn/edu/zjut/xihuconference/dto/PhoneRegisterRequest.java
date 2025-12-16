package cn.edu.zjut.xihuconference.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 手机号注册请求
 */
@Schema(description = "手机号注册请求")
@Data
public class PhoneRegisterRequest {
    
    @Schema(description = "用户名", required = true)
    private String username;
    
    @Schema(description = "手机号", required = true)
    private String phone;
    
    @Schema(description = "密码", required = true)
    private String password;
}
