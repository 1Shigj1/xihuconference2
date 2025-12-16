package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.vo.AgendaDetailVO;
import cn.edu.zjut.xihuconference.vo.AgendaListVO;
import cn.edu.zjut.xihuconference.dto.SubscribeRequest;
import cn.edu.zjut.xihuconference.entity.ConferenceAgenda;
import cn.edu.zjut.xihuconference.service.ConferenceAgendaService;
import cn.edu.zjut.xihuconference.service.UserAgendaSubscriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 议程Controller
 */
@RestController
@RequestMapping("/api/agenda")
@CrossOrigin
public class AgendaController {

    @Autowired
    private ConferenceAgendaService agendaService;
    
    @Autowired
    private UserAgendaSubscriptionService subscriptionService;

    /**
     * 查询议程列表
     */
    @GetMapping("/list")
    public Result<List<AgendaListVO>> getList(
            @RequestParam Long conferenceId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        List<AgendaListVO> list = agendaService.getAgendaList(conferenceId, date);
        return Result.success(list);
    }

    /**
     * 获取议程详情(含日程项和嘉宾)
     */
    @GetMapping("/{id}")
    public Result<AgendaDetailVO> getDetail(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        AgendaDetailVO detail = agendaService.getAgendaDetail(id, userId);
        return Result.success(detail);
    }

    /**
     * 订阅/取消订阅议程
     */
    @PostMapping("/subscribe")
    public Result<String> subscribe(@RequestBody SubscribeRequest request) {
        System.out.println("收到订阅请求: userId=" + request.getUserId() + ", agendaId=" + request.getAgendaId() + ", action=" + request.getAction());
        
        if (request.getUserId() == null || request.getAgendaId() == null) {
            System.out.println("参数错误: userId或agendaId为空");
            return Result.error("参数错误");
        }
        
        boolean success;
        String message;
        
        if ("subscribe".equals(request.getAction())) {
            success = subscriptionService.subscribe(request.getUserId(), request.getAgendaId());
            message = success ? "订阅成功" : "订阅失败";
            System.out.println("订阅结果: " + success);
        } else if ("unsubscribe".equals(request.getAction())) {
            System.out.println("执行取消订阅操作...");
            success = subscriptionService.unsubscribe(request.getUserId(), request.getAgendaId());
            message = success ? "取消订阅成功" : "取消订阅失败";
            System.out.println("取消订阅结果: " + success + ", 消息: " + message);
        } else {
            System.out.println("action参数错误: " + request.getAction());
            return Result.error("action参数错误,应为subscribe或unsubscribe");
        }
        
        Result<String> result = success ? Result.success(message) : Result.error(message);
        System.out.println("返回结果: code=" + result.getCode() + ", message=" + result.getMessage());
        return result;
    }

    /**
     * 创建议程
     */
    @PostMapping
    public Result<ConferenceAgenda> create(@RequestBody ConferenceAgenda agenda) {
        if (agenda.getConferenceId() == null || agenda.getTitle() == null) {
            return Result.error("参数错误：会议ID和标题不能为空");
        }
        boolean success = agendaService.save(agenda);
        return success ? Result.success("创建成功", agenda) : Result.error("创建失败");
    }

    /**
     * 更新议程
     */
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody ConferenceAgenda agenda) {
        agenda.setId(id);
        boolean success = agendaService.updateById(agenda);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除议程
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = agendaService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}
