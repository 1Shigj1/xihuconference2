package cn.edu.zjut.xihuconference.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 微信登录请求
 */
@Schema(description = "微信登录请求对象")
@Data
public class WxLoginRequest {
    
    @Schema(description = "微信登录凭证code", example = "081234abcd")
    private String code;
}
