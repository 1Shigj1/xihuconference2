package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.AgendaItemGuest;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 日程嘉宾关联Service接口
 */
public interface AgendaItemGuestService extends IService<AgendaItemGuest> {
    
    /**
     * 批量保存环节嘉宾关联
     */
    void saveItemGuests(Long itemId, List<Long> guestIds);
    
    /**
     * 获取环节的嘉宾ID列表
     */
    List<Long> getGuestIdsByItemId(Long itemId);
}
