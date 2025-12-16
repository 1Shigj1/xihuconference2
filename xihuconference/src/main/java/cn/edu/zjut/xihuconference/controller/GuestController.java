package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Guest;
import cn.edu.zjut.xihuconference.service.GuestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 嘉宾Controller
 */
@RestController
@RequestMapping("/api/guests")
@CrossOrigin
public class GuestController {

    @Autowired
    private GuestService guestService;

    /**
     * 查询嘉宾列表
     */
    @GetMapping("/list")
    public Result<List<Guest>> getList(@RequestParam(required = false) String search) {
        List<Guest> list = guestService.lambdaQuery()
                .like(search != null && !search.isEmpty(), Guest::getName, search)
                .or()
                .like(search != null && !search.isEmpty(), Guest::getIntro, search)
                .list();
        return Result.success(list);
    }

    /**
     * 根据ID查询嘉宾
     */
    @GetMapping("/{id}")
    public Result<Guest> getById(@PathVariable Long id) {
        Guest guest = guestService.getById(id);
        return Result.success(guest);
    }
}
