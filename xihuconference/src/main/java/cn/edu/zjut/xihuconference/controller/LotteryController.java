package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.service.LotteryService;
import cn.edu.zjut.xihuconference.service.PrizeService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 抽奖管理Controller
 */
@RestController
@RequestMapping("/api/lottery")
@CrossOrigin
public class LotteryController {
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("lotteryServiceV2")
    private LotteryService lotteryService;
    
    @Autowired
    private PrizeService prizeService;
    
    /**
     * 获取大会奖品列表（直接从数据库查询，避免缓存序列化问题）
     */
    @GetMapping("/prizes")
    public Result<List<Prize>> getPrizes(@RequestParam Long conferenceId) {
        List<Prize> prizes = prizeService.lambdaQuery()
                .eq(Prize::getConferenceId, conferenceId)
                .list();
        return Result.success(prizes);
    }
    
    /**
     * 执行抽奖
     */
    @PostMapping("/draw")
    public Result<Map<String, Object>> draw(
            @RequestParam Long userId,
            @RequestParam Long conferenceId) {
        try {
            Prize prize = lotteryService.drawLottery(userId, conferenceId);
            
            Map<String, Object> result = new HashMap<>();
            if (prize != null) {
                result.put("isWin", true);
                result.put("prize", prize);
                result.put("message", "恭喜中奖：" + prize.getName());
            } else {
                result.put("isWin", false);
                result.put("prize", null);
                result.put("message", "很遗憾，未中奖");
            }
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 获取用户抽奖记录
     */
    @GetMapping("/records")
    public Result<Page<LotteryRecord>> getRecords(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<LotteryRecord> records = lotteryService.getUserLotteryRecords(userId, current, size);
        return Result.success(records);
    }
    
    /**
     * 获取抽奖统计
     */
    @GetMapping("/stats/{userId}")
    public Result<Map<String, Object>> getStats(@PathVariable Long userId) {
        // 统计总抽奖次数
        long totalDraws = lotteryService.lambdaQuery()
                .eq(LotteryRecord::getUserId, userId)
                .count();
        
        // 统计中奖次数
        long winCount = lotteryService.lambdaQuery()
                .eq(LotteryRecord::getUserId, userId)
                .eq(LotteryRecord::getIsWin, true)
                .count();
        
        // 计算中奖率
        double winRate = totalDraws > 0 ? (double) winCount / totalDraws * 100 : 0;
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDraws", totalDraws);
        stats.put("winCount", winCount);
        stats.put("winRate", String.format("%.2f%%", winRate));
        
        return Result.success(stats);
    }
}
