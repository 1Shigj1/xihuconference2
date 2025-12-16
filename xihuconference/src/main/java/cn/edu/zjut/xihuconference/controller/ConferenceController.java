package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Conference;
import cn.edu.zjut.xihuconference.service.ConferenceService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 大会管理Controller
 */
@RestController
@RequestMapping("/api/conference")
@CrossOrigin
public class ConferenceController {
    
    @Autowired
    private ConferenceService conferenceService;
    
    /**
     * 分页查询大会列表
     */
    @GetMapping("/page")
    public Result<Page<Conference>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer year) {
        Page<Conference> page = conferenceService.pageList(current, size, name, year);
        return Result.success(page);
    }
    
    /**
     * 查询所有大会
     */
    @GetMapping("/list")
    public Result<List<Conference>> list() {
        List<Conference> list = conferenceService.list();
        return Result.success(list);
    }
    
    /**
     * 根据ID查询大会
     */
    @GetMapping("/{id}")
    public Result<Conference> getById(@PathVariable Long id) {
        Conference conference = conferenceService.getById(id);
        if (conference != null) {
            return Result.success(conference);
        }
        return Result.error("大会不存在");
    }
    
    /**
     * 新增大会
     */
    @PostMapping
    public Result<String> add(@RequestBody Conference conference) {
        boolean success = conferenceService.save(conference);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }
    
    /**
     * 修改大会
     */
    @PutMapping
    public Result<String> update(@RequestBody Conference conference) {
        boolean success = conferenceService.updateById(conference);
        if (success) {
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }
    
    /**
     * 删除大会
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = conferenceService.removeById(id);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
}
