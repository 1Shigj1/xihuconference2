package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import cn.edu.zjut.xihuconference.entity.*;
import cn.edu.zjut.xihuconference.service.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户管理Controller
 */
@Tag(name = "用户管理", description = "用户信息管理相关接口")
@RestController
@RequestMapping("/api/user")
@CrossOrigin
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private PointLogService pointLogService;
    
    @Autowired
    private LotteryRecordService lotteryService;
    
    @Autowired
    private PrizeService prizeService;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("orderServiceV2")
    private OrderService orderService;
    
    @Autowired
    private UserAgendaSubscriptionService subscriptionService;
    
    @Autowired
    private ConferenceAgendaService conferenceAgendaService;
    
    @Autowired
    private ActivityService activityService;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("activityParticipationServiceV2")
    private ActivityParticipationService participationService;
    
    @Autowired
    private MinioService minioService;
    
    /**
     * 分页查询用户列表
     */
    @Operation(summary = "分页查询用户", description = "支持按昵称和手机号搜索")
    @GetMapping("/page")
    public Result<Page<User>> page(
            @Parameter(description = "当前页码") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "昵称(模糊查询)") @RequestParam(required = false) String nickname,
            @Parameter(description = "手机号") @RequestParam(required = false) String phone) {
        Page<User> page = userService.pageList(current, size, nickname, phone);
        return Result.success(page);
    }
    /**
     * 查询所有用户
     */
    @Operation(summary = "查询所有用户", description = "获取系统中所有用户列表")
    @GetMapping("/list")
    public Result<List<User>> list() {
        List<User> list = userService.list();
        return Result.success(list);
    }
    
    /**
     * 根据ID查询用户
     */
    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user != null) {
            return Result.success(user);
        }
        return Result.error("用户不存在");
    }
    
    /**
     * 根据openid查询用户
     */
    @GetMapping("/openid/{openid}")
    public Result<User> getByOpenid(@PathVariable String openid) {
        User user = userService.getByOpenid(openid);
        if (user != null) {
            return Result.success(user);
        }
        return Result.error("用户不存在");
    }
    
    /**
     * 新增用户
     */
    @PostMapping
    public Result<String> add(@RequestBody User user) {
        boolean success = userService.save(user);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }
    
    /**
     * 修改用户
     */
    @PutMapping
    public Result<String> update(@RequestBody User user) {
        boolean success = userService.updateById(user);
        if (success) {
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }
    
    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = userService.removeById(id);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
    
    /**
     * 禁用/启用用户
     */
    @PutMapping("/status")
    public Result<String> updateStatus(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        Integer status = Integer.valueOf(params.get("status").toString());
        
        User user = new User();
        user.setId(userId);
        user.setStatus(status);
        
        boolean success = userService.updateById(user);
        if (success) {
            String message = status == 0 ? "用户已禁用" : (status == 2 ? "用户已冻结" : "用户已启用");
            return Result.success(message);
        }
        return Result.error("操作失败");
    }
    
    /**
     * 重置用户密码
     */
    @PutMapping("/reset-password")
    public Result<String> resetPassword(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        String newPassword = params.get("newPassword").toString();
        
        // TODO: 密码加密(使用BCrypt或其他加密算法)
        // String encodedPassword = passwordEncoder.encode(newPassword);
        
        User user = new User();
        user.setId(userId);
        user.setPassword(newPassword); // 实际应用中应该加密
        
        boolean success = userService.updateById(user);
        if (success) {
            return Result.success("密码重置成功");
        }
        return Result.error("密码重置失败");
    }
    
    /**
     * 用户修改密码
     */
    @Operation(summary = "用户修改密码", description = "用户修改自己的密码")
    @PutMapping("/change-password")
    public Result<String> changePassword(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        String oldPassword = params.get("oldPassword").toString();
        String newPassword = params.get("newPassword").toString();
        
        // 验证用户是否存在
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        // 验证旧密码
        String oldPasswordMd5 = org.springframework.util.DigestUtils.md5DigestAsHex(oldPassword.getBytes());
        if (!oldPasswordMd5.equals(user.getPassword())) {
            return Result.error("原密码错误");
        }
        
        // 更新密码（MD5加密）
        String newPasswordMd5 = org.springframework.util.DigestUtils.md5DigestAsHex(newPassword.getBytes());
        user.setPassword(newPasswordMd5);
        
        boolean success = userService.updateById(user);
        if (success) {
            return Result.success("密码修改成功");
        }
        return Result.error("密码修改失败");
    }
    
    /**
     * 每日签到
     */
    @PostMapping("/signin")
    public Result<String> signIn(@RequestParam Long userId) {
        // 检查今日是否已签到
        LocalDate today = LocalDate.now();
        long count = pointLogService.lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .eq(PointLog::getChangeType, 1) // 签到类型
                .ge(PointLog::getCreateTime, today.atStartOfDay())
                .lt(PointLog::getCreateTime, today.plusDays(1).atStartOfDay())
                .count();
        
        if (count > 0) {
            return Result.error("今日已签到");
        }
        
        // 签到奖励10积分
        boolean success = pointLogService.logPoints(userId, 1, 10, "每日签到");
        return success ? Result.success("签到成功,获得10积分") : Result.error("签到失败");
    }
    
    /**
     * 积分抽奖
     */
    @PostMapping("/lottery")
    public Result<Map<String, Object>> lottery(
            @RequestParam Long userId,
            @RequestParam Long conferenceId) {
        
        try {
            Long prizeId = lotteryService.doLottery(userId, conferenceId);
            
            Map<String, Object> result = new HashMap<>();
            if (prizeId != null) {
                // 中奖
                Prize prize = prizeService.getById(prizeId);
                result.put("isWin", true);
                result.put("prize", prize);
                return Result.success(result);
            } else {
                // 未中奖
                result.put("isWin", false);
                return Result.success(result);
            }
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 我的活动（已报名）
     */
    @GetMapping("/my-activities")
    public Result<List<Map<String, Object>>> getMyActivities(@RequestParam Long userId) {
        // 查询用户参与记录
        List<ActivityParticipation> participations = participationService.lambdaQuery()
                .eq(ActivityParticipation::getUserId, userId)
                .orderByDesc(ActivityParticipation::getCreateTime)
                .list();
        
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (ActivityParticipation part : participations) {
            Map<String, Object> map = new HashMap<>();
            map.put("participationId", part.getId());
            map.put("joinTime", part.getCreateTime());
            map.put("sourceType", part.getSourceType());
            
            // 查询活动详情
            Activity activity = activityService.getById(part.getActivityId());
            if (activity != null) {
                map.put("activityId", activity.getId());
                map.put("title", activity.getTitle());
                map.put("startTime", activity.getStartTime());
                map.put("endTime", activity.getEndTime());
                map.put("coverUrl", activity.getCoverImage());
                map.put("status", activity.getStatus());
                map.put("isPaid", activity.getIsPaid());
            } else {
                map.put("activityId", part.getActivityId());
                map.put("title", "活动已失效");
            }
            
            result.add(map);
        }
        
        return Result.success(result);
    }
    
    /**
     * 我的免费活动（已报名）
     */
    @GetMapping("/my-free-activities")
    public Result<List<Map<String, Object>>> getMyFreeActivities(@RequestParam Long userId) {
        // 查询用户参与记录
        List<ActivityParticipation> participations = participationService.lambdaQuery()
                .eq(ActivityParticipation::getUserId, userId)
                .orderByDesc(ActivityParticipation::getCreateTime)
                .list();
        
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (ActivityParticipation part : participations) {
            // 查询活动详情
            Activity activity = activityService.getById(part.getActivityId());
            // 只返回免费活动
            if (activity != null && !activity.getIsPaid()) {
                Map<String, Object> map = new HashMap<>();
                map.put("participationId", part.getId());
                map.put("joinTime", part.getCreateTime());
                map.put("sourceType", part.getSourceType());
                
                map.put("activityId", activity.getId());
                map.put("title", activity.getTitle());
                map.put("startTime", activity.getStartTime());
                map.put("endTime", activity.getEndTime());
                map.put("coverUrl", activity.getCoverImage());
                map.put("status", activity.getStatus());
                map.put("isPaid", activity.getIsPaid());
                
                result.add(map);
            }
        }
        
        return Result.success(result);
    }

    /**
     * 我的订单
     */
    @GetMapping("/my-orders")
    public Result<List<Map<String, Object>>> getMyOrders(@RequestParam Long userId) {
        List<Order> orders = orderService.lambdaQuery()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreateTime)
                .list();
        
        // 关联查询活动详情
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Order order : orders) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("status", order.getStatus());
            map.put("totalPrice", order.getAmount());
            map.put("quantity", 1); // 默认数量
            map.put("createTime", order.getCreateTime());
            
            // 查询活动信息
            if (order.getActivityId() != null) {
                Activity activity = activityService.getById(order.getActivityId());
                if (activity != null) {
                    map.put("activityTitle", activity.getTitle());
                    map.put("activityTime", activity.getStartTime());
                } else {
                    map.put("activityTitle", "活动详情");
                }
            } else {
                map.put("activityTitle", "活动详情");
            }
            
            result.add(map);
        }
        
        return Result.success(result);
    }
    
    /**
     * 我的议程订阅
     */
    @GetMapping("/my-agendas")
    public Result<List<Map<String, Object>>> getMyAgendas(@RequestParam Long userId) {
        List<UserAgendaSubscription> subscriptions = subscriptionService.lambdaQuery()
                .eq(UserAgendaSubscription::getUserId, userId)
                .list();
        
        // 关联查询议程详情
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (UserAgendaSubscription sub : subscriptions) {
            ConferenceAgenda agenda = conferenceAgendaService.getById(sub.getAgendaId());
            if (agenda != null) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", sub.getId());
                map.put("agendaId", agenda.getId());
                map.put("title", agenda.getTitle());
                map.put("agendaDate", agenda.getAgendaDate());
                map.put("startTime", agenda.getStartTime());
                map.put("endTime", agenda.getEndTime());
                map.put("location", agenda.getLocation());
                map.put("tags", agenda.getTags());
                map.put("createTime", sub.getCreateTime());
                result.add(map);
            }
        }
        
        // 按照议程日期和开始时间排序
        result.sort((a, b) -> {
            LocalDate dateA = (LocalDate) a.get("agendaDate");
            LocalDate dateB = (LocalDate) b.get("agendaDate");
            
            if (dateA == null && dateB == null) return 0;
            if (dateA == null) return 1;
            if (dateB == null) return -1;
            
            int dateCompare = dateA.compareTo(dateB);
            if (dateCompare != 0) return dateCompare;
            
            // 日期相同，比较开始时间
            LocalTime timeA = (LocalTime) a.get("startTime");
            LocalTime timeB = (LocalTime) b.get("startTime");
            
            if (timeA == null && timeB == null) return 0;
            if (timeA == null) return 1;
            if (timeB == null) return -1;
            
            return timeA.compareTo(timeB);
        });
        
        return Result.success(result);
    }
    
    /**
     * 我的中奖记录
     */
    @GetMapping("/my-prizes")
    public Result<List<Map<String, Object>>> getMyPrizes(@RequestParam Long userId) {
        List<LotteryRecord> records = lotteryService.lambdaQuery()
                .eq(LotteryRecord::getUserId, userId)
                .eq(LotteryRecord::getIsWin, true)
                .orderByDesc(LotteryRecord::getCreateTime)
                .list();
        
        // 关联查询奖品详情
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (LotteryRecord record : records) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", record.getId());
            map.put("createTime", record.getCreateTime());
            
            // 查询奖品信息
            if (record.getPrizeId() != null) {
                Prize prize = prizeService.getById(record.getPrizeId());
                if (prize != null) {
                    map.put("prizeName", prize.getName());
                    map.put("prizeImage", prize.getImageUrl());
                } else {
                    map.put("prizeName", "奖品名称");
                    map.put("prizeImage", "");
                }
            } else {
                map.put("prizeName", "谢谢参与");
                map.put("prizeImage", "");
            }
            
            result.add(map);
        }
        
        return Result.success(result);
    }
    
    /**
     * 我的积分流水
     */
    @GetMapping("/point-logs")
    public Result<List<Map<String, Object>>> getPointLogs(@RequestParam Long userId) {
        // 获取用户当前积分
        User user = userService.getById(userId);
        Integer currentBalance = user != null ? user.getPointsBalance() : 0;
        
        List<PointLog> logs = pointLogService.lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .orderByDesc(PointLog::getCreateTime)
                .last("LIMIT 50")
                .list();
        
        // 转换为Map返回，并计算每条记录的余额
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        Integer balance = currentBalance;
        
        for (int i = 0; i < logs.size(); i++) {
            PointLog log = logs.get(i);
            Map<String, Object> map = new HashMap<>();
            map.put("id", log.getId());
            map.put("changeAmount", log.getAmount());
            map.put("changeReason", log.getDescription());
            
            // 当前余额就是这条记录后的余额
            // 因为是倒序，所以当前余额减去变动就是之前的余额
            map.put("balanceAfter", balance);
            map.put("createTime", log.getCreateTime());
            
            result.add(map);
            
            // 为下一条记录计算余额（倒序，所以减去当前变动）
            balance = balance - log.getAmount();
        }
        
        return Result.success(result);
    }
    
    /**
     * 上传用户头像
     */
    @Operation(summary = "上传用户头像", description = "用户上传头像图片")
    @PostMapping("/{id}/avatar")
    public Result<Map<String, String>> uploadAvatar(
            @Parameter(description = "用户ID") @PathVariable Long id,
            @Parameter(description = "头像图片文件") @RequestParam("file") MultipartFile file) {
        try {
            // 验证用户是否存在
            User user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            // 验证文件大小（最大2MB）
            if (file.getSize() > 2 * 1024 * 1024) {
                return Result.error("头像图片大小不能超过2MB");
            }

            // 上传到MinIO - 用户头像目录
            String avatarUrl = minioService.uploadFile(file, MinioPathConfig.USER_AVATAR_PATH, true);
            
            // 更新用户头像URL
            user.setAvatarUrl(avatarUrl);
            boolean success = userService.updateById(user);
            
            if (success) {
                Map<String, String> result = new HashMap<>();
                result.put("url", avatarUrl);
                result.put("fileName", file.getOriginalFilename());
                return Result.success(result);
            } else {
                return Result.error("更新用户头像失败");
            }
        } catch (Exception e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }
}
