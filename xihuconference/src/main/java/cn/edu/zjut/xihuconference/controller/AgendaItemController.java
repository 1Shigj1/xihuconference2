package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.AgendaItem;
import cn.edu.zjut.xihuconference.service.AgendaItemService;
import cn.edu.zjut.xihuconference.service.AgendaItemGuestService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 议程环节管理控制器
 */
@Tag(name = "议程环节管理", description = "AgendaItem Management")
@RestController
@RequestMapping("/api/agenda-items")
@RequiredArgsConstructor
public class AgendaItemController {

    private final AgendaItemService agendaItemService;
    private final AgendaItemGuestService agendaItemGuestService;

    /**
     * 获取指定议程的所有环节
     */
    @Operation(summary = "获取议程环节列表")
    @GetMapping("/list/{agendaId}")
    public Result<List<AgendaItem>> getItemsByAgendaId(@PathVariable Long agendaId) {
        LambdaQueryWrapper<AgendaItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgendaItem::getAgendaId, agendaId)
               .orderByAsc(AgendaItem::getSortOrder, AgendaItem::getStartTime);
        List<AgendaItem> items = agendaItemService.list(wrapper);
        return Result.success(items);
    }

    /**
     * 新增环节
     */
    @Operation(summary = "新增议程环节")
    @PostMapping
    public Result<Long> addItem(@RequestBody Map<String, Object> params) {
        AgendaItem item = new AgendaItem();
        item.setAgendaId(Long.valueOf(params.get("agendaId").toString()));
        item.setSubject(params.get("subject").toString());
        item.setStartTime(java.time.LocalTime.parse(params.get("startTime").toString()));
        item.setEndTime(java.time.LocalTime.parse(params.get("endTime").toString()));
        item.setSortOrder((Integer) params.get("sortOrder"));
        
        agendaItemService.save(item);
        
        // 保存嘉宾关联
        if (params.containsKey("guestIds") && params.get("guestIds") != null) {
            List<Long> guestIds = convertToLongList(params.get("guestIds"));
            if (!guestIds.isEmpty()) {
                agendaItemGuestService.saveItemGuests(item.getId(), guestIds);
            }
        }
        
        return Result.success(item.getId());
    }

    /**
     * 更新环节
     */
    @Operation(summary = "更新议程环节")
    @PutMapping
    public Result<String> updateItem(@RequestBody Map<String, Object> params) {
        AgendaItem item = new AgendaItem();
        item.setId(Long.valueOf(params.get("id").toString()));
        item.setAgendaId(Long.valueOf(params.get("agendaId").toString()));
        item.setSubject(params.get("subject").toString());
        item.setStartTime(java.time.LocalTime.parse(params.get("startTime").toString()));
        item.setEndTime(java.time.LocalTime.parse(params.get("endTime").toString()));
        item.setSortOrder((Integer) params.get("sortOrder"));
        
        agendaItemService.updateById(item);
        
        // 更新嘉宾关联
        if (params.containsKey("guestIds")) {
            List<Long> guestIds = params.get("guestIds") != null ? 
                convertToLongList(params.get("guestIds")) : new java.util.ArrayList<>();
            agendaItemGuestService.saveItemGuests(item.getId(), guestIds);
        }
        
        return Result.success("环节更新成功");
    }
    
    /**
     * 转换为Long列表（处理前端传来的Number数组）
     */
    private List<Long> convertToLongList(Object obj) {
        List<Long> result = new java.util.ArrayList<>();
        if (obj instanceof java.util.List) {
            for (Object item : (java.util.List<?>) obj) {
                if (item instanceof Number) {
                    result.add(((Number) item).longValue());
                } else if (item != null) {
                    result.add(Long.valueOf(item.toString()));
                }
            }
        }
        return result;
    }

    /**
     * 删除环节
     */
    @Operation(summary = "删除议程环节")
    @DeleteMapping("/{id}")
    public Result<String> deleteItem(@PathVariable Long id) {
        agendaItemService.removeById(id);
        return Result.success("环节删除成功");
    }

    /**
     * 批量更新排序
     */
    @Operation(summary = "批量更新环节排序")
    @PutMapping("/batch-sort")
    public Result<String> batchUpdateSort(@RequestBody List<AgendaItem> items) {
        agendaItemService.updateBatchById(items);
        return Result.success("排序更新成功");
    }
    
    /**
     * 获取环节关联的嘉宾ID列表
     */
    @Operation(summary = "获取环节嘉宾ID列表")
    @GetMapping("/{itemId}/guests")
    public Result<List<Long>> getItemGuests(@PathVariable Long itemId) {
        List<Long> guestIds = agendaItemGuestService.getGuestIdsByItemId(itemId);
        return Result.success(guestIds);
    }
}
