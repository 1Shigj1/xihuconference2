package cn.edu.zjut.xihuconference.dto;

import cn.edu.zjut.xihuconference.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应
 */
@Schema(description = "登录响应对象")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    
    @Schema(description = "访问令牌")
    private String token;
    
    @Schema(description = "用户信息")
    private User userInfo;
}
