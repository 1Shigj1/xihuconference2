package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.dto.LoginResponse;
import cn.edu.zjut.xihuconference.dto.PhoneLoginRequest;
import cn.edu.zjut.xihuconference.dto.PhoneRegisterRequest;
import cn.edu.zjut.xihuconference.dto.WxLoginRequest;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 认证Controller
 */
@Tag(name = "认证管理", description = "用户登录认证相关接口")
@RestController
@RequestMapping("/api/auth")
@CrossOrigin
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    /**
     * 微信小程序登录
     * TODO: 实际环境需要调用微信API获取openid
     */
    @Operation(summary = "微信小程序登录", description = "通过微信code进行登录，返回token和用户信息")
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody WxLoginRequest request) {
        // 模拟：直接使用code作为openid
        String openid = "wx_" + request.getCode();
        
        User user = userService.getByOpenid(openid);
        if (user == null) {
            // 自动注册
            user = new User();
            user.setOpenid(openid);
            user.setNickname("用户" + System.currentTimeMillis());
            user.setRoleType(1);
            user.setPointsBalance(0);
            userService.save(user);
        }
        
        // 生成token(简化版，实际应使用JWT)
        String token = "TOKEN_" + user.getId() + "_" + System.currentTimeMillis();
        
        LoginResponse response = new LoginResponse(token, user);
        return Result.success(response);
    }
    
    /**
     * 手机号登录
     */
    @Operation(summary = "手机号登录", description = "通过用户名/手机号和密码进行登录")
    @PostMapping("/login/phone")
    public Result<LoginResponse> loginByPhone(@RequestBody PhoneLoginRequest request) {
        // 参数校验
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            return Result.error("密码不能为空");
        }
        
        // 查询用户（支持用户名或手机号登录）
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
            .eq("nickname", request.getUsername())
            .or()
            .eq("phone", request.getUsername())
        );
        User user = userService.getOne(queryWrapper);
        
        if (user == null) {
            return Result.error("用户名或密码错误");
        }
        
        // 验证密码
        String inputPasswordMd5 = DigestUtils.md5DigestAsHex(request.getPassword().getBytes());
        if (!inputPasswordMd5.equals(user.getPassword())) {
            return Result.error("用户名或密码错误");
        }
        
        // 检查用户状态
        if (user.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }
        if (user.getStatus() == 2) {
            return Result.error("账号已被冻结");
        }
        
        // 生成token(简化版，实际应使用JWT)
        String token = "TOKEN_" + user.getId() + "_" + System.currentTimeMillis();
        
        LoginResponse response = new LoginResponse(token, user);
        return Result.success("登录成功", response);
    }
    
    /**
     * 手机号注册
     */
    @Operation(summary = "手机号注册", description = "通过手机号、用户名和密码进行注册")
    @PostMapping("/register/phone")
    public Result<LoginResponse> registerByPhone(@RequestBody PhoneRegisterRequest request) {
        // 参数校验
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (request.getPhone() == null || request.getPhone().trim().isEmpty()) {
            return Result.error("手机号不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            return Result.error("密码不能为空");
        }
        
        // 检查手机号是否已注册
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", request.getPhone());
        User existingUser = userService.getOne(queryWrapper);
        if (existingUser != null) {
            return Result.error("该手机号已被注册");
        }
        
        // 检查用户名是否已存在
        QueryWrapper<User> nicknameQuery = new QueryWrapper<>();
        nicknameQuery.eq("nickname", request.getUsername());
        User existingUsername = userService.getOne(nicknameQuery);
        if (existingUsername != null) {
            return Result.error("该用户名已被使用");
        }
        
        // 创建新用户
        User user = new User();
        // 为手机号注册用户生成唯一的openid（使用phone前缀）
        user.setOpenid("phone_" + request.getPhone());
        user.setNickname(request.getUsername());
        user.setPhone(request.getPhone());
        // 使用MD5加密密码（实际项目建议使用BCrypt）
        user.setPassword(DigestUtils.md5DigestAsHex(request.getPassword().getBytes()));
        user.setRoleType(1); // 默认普通用户
        user.setPointsBalance(0);
        user.setStatus(1); // 正常状态
        
        boolean saved = userService.save(user);
        if (!saved) {
            return Result.error("注册失败，请稍后重试");
        }
        
        // 生成token(简化版，实际应使用JWT)
        String token = "TOKEN_" + user.getId() + "_" + System.currentTimeMillis();
        
        LoginResponse response = new LoginResponse(token, user);
        return Result.success("注册成功", response);
    }
}
