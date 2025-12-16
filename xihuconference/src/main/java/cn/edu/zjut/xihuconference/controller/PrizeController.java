package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.service.PrizeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 奖品管理Controller
 */
@Tag(name = "奖品管理")
@RestController
@RequestMapping("/api/prizes")
public class PrizeController {

    @Autowired
    private PrizeService prizeService;

    /**
     * 获取所有奖品列表
     */
    @Operation(summary = "获取奖品列表")
    @GetMapping
    public Result<List<Prize>> list(@RequestParam Long conferenceId) {
        List<Prize> prizes = prizeService.lambdaQuery()
                .eq(Prize::getConferenceId, conferenceId)
                .list();
        return Result.success(prizes);
    }

    /**
     * 新增奖品（自动计算概率）
     */
    @Operation(summary = "新增奖品", description = "新增奖品后会自动重新计算所有奖品的中奖概率")
    @PostMapping
    public Result<String> add(@RequestBody Prize prize) {
        if (prize.getValue() == null || prize.getValue() <= 0) {
            return Result.error("奖品价值必须大于0");
        }
        
        boolean success = prizeService.saveAndRecalculate(prize);
        
        if (success) {
            return Result.success("新增成功，已自动重新计算所有奖品概率");
        } else {
            return Result.error("新增失败");
        }
    }

    /**
     * 更新奖品（自动计算概率）
     */
    @Operation(summary = "更新奖品", description = "更新奖品后会自动重新计算所有奖品的中奖概率")
    @PutMapping
    public Result<String> update(@RequestBody Prize prize) {
        if (prize.getId() == null) {
            return Result.error("奖品ID不能为空");
        }
        
        if (prize.getValue() == null || prize.getValue() <= 0) {
            return Result.error("奖品价值必须大于0");
        }
        
        boolean success = prizeService.updateAndRecalculate(prize);
        
        if (success) {
            return Result.success("更新成功，已自动重新计算所有奖品概率");
        } else {
            return Result.error("更新失败");
        }
    }

    /**
     * 删除奖品（自动重新计算概率）
     */
    @Operation(summary = "删除奖品", description = "删除奖品后会自动重新计算剩余奖品的中奖概率")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        Prize prize = prizeService.getById(id);
        if (prize == null) {
            return Result.error("奖品不存在");
        }
        
        Long conferenceId = prize.getConferenceId();
        boolean success = prizeService.removeById(id);
        
        if (success) {
            // 删除后重新计算剩余奖品的概率
            prizeService.recalculateProbabilities(conferenceId);
            return Result.success("删除成功，已自动重新计算剩余奖品概率");
        } else {
            return Result.error("删除失败");
        }
    }

    /**
     * 手动触发重新计算概率
     */
    @Operation(summary = "手动重新计算概率", description = "手动触发重新计算指定大会的所有奖品概率")
    @PostMapping("/recalculate")
    public Result<String> recalculate(@RequestParam Long conferenceId) {
        prizeService.recalculateProbabilities(conferenceId);
        return Result.success("已重新计算所有奖品概率");
    }
}
