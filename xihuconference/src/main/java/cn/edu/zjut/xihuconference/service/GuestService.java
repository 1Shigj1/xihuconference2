package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Guest;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 嘉宾Service接口
 */
public interface GuestService extends IService<Guest> {
    
    /**
     * 根据日程细项ID查询嘉宾列表
     * @param itemId 日程细项ID
     * @return 嘉宾列表
     */
    List<Guest> getGuestsByItemId(Long itemId);
}
