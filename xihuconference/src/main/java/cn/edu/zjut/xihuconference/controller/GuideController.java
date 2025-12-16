package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.ConferenceGuide;
import cn.edu.zjut.xihuconference.service.ConferenceGuideService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 参会指南Controller
 */
@RestController
@RequestMapping("/api/guide")
@CrossOrigin
public class GuideController {

    @Autowired
    private ConferenceGuideService guideService;

    /**
     * 获取参会指南列表(按模块分组)
     */
    @GetMapping("/list")
    public Result<List<ConferenceGuide>> getList(
            @RequestParam Long conferenceId,
            @RequestParam(required = false) String moduleName) {
        
        List<ConferenceGuide> list = guideService.lambdaQuery()
                .eq(ConferenceGuide::getConferenceId, conferenceId)
                .eq(moduleName != null, ConferenceGuide::getModuleName, moduleName)
                .orderByAsc(ConferenceGuide::getSortOrder)
                .list();
        
        return Result.success(list);
    }

    /**
     * 获取指南详情
     */
    @GetMapping("/{id}")
    public Result<ConferenceGuide> getById(@PathVariable Long id) {
        ConferenceGuide guide = guideService.getById(id);
        return Result.success(guide);
    }
}
