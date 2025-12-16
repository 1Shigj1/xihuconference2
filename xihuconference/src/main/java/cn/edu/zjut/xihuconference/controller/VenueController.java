package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Venue;
import cn.edu.zjut.xihuconference.service.VenueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 场馆Controller
 */
@RestController
@RequestMapping("/api/venue")
@CrossOrigin
public class VenueController {

    @Autowired
    private VenueService venueService;

    /**
     * 获取场馆列表
     */
    @GetMapping("/list")
    public Result<List<Venue>> getList(@RequestParam Long conferenceId) {
        List<Venue> list = venueService.lambdaQuery()
                .eq(Venue::getConferenceId, conferenceId)
                .list();
        return Result.success(list);
    }

    /**
     * 获取场馆详情
     */
    @GetMapping("/{id}")
    public Result<Venue> getById(@PathVariable Long id) {
        Venue venue = venueService.getById(id);
        return Result.success(venue);
    }

    /**
     * 新增场馆
     */
    @PostMapping
    public Result<String> add(@RequestBody Venue venue) {
        // 如果imageUrls为空或空字符串，设置为空JSON数组
        if (venue.getImageUrls() == null || venue.getImageUrls().trim().isEmpty()) {
            venue.setImageUrls("[]");
        }
        boolean success = venueService.save(venue);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }

    /**
     * 修改场馆
     */
    @PutMapping
    public Result<String> update(@RequestBody Venue venue) {
        // 如果imageUrls为空或空字符串，设置为空JSON数组
        if (venue.getImageUrls() == null || venue.getImageUrls().trim().isEmpty()) {
            venue.setImageUrls("[]");
        }
        boolean success = venueService.updateById(venue);
        if (success) {
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }

    /**
     * 删除场馆
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = venueService.removeById(id);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
}
