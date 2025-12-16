package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Conference;
import cn.edu.zjut.xihuconference.entity.ConferenceGuide;
import cn.edu.zjut.xihuconference.entity.Venue;
import cn.edu.zjut.xihuconference.service.ConferenceService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 全局配置Controller
 */
@RestController
@RequestMapping("/api/global")
@CrossOrigin
public class GlobalController {
    
    @Autowired
    private ConferenceService conferenceService;
    
    /**
     * 获取当前大会信息
     */
    @GetMapping("/conference/current")
    public Result<Conference> getCurrentConference() {
        Conference conference = conferenceService.lambdaQuery()
                .in(Conference::getStatus, 0, 1) // 筹备或进行中
                .orderByDesc(Conference::getYear)
                .last("LIMIT 1")
                .one();
        
        if (conference != null) {
            return Result.success(conference);
        }
        return Result.error("暂无进行中的大会");
    }
}
