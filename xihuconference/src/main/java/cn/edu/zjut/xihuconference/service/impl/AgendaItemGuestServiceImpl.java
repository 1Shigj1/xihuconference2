package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.AgendaItemGuest;
import cn.edu.zjut.xihuconference.mapper.AgendaItemGuestMapper;
import cn.edu.zjut.xihuconference.service.AgendaItemGuestService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 日程嘉宾关联Service实现类
 */
@Service
public class AgendaItemGuestServiceImpl extends ServiceImpl<AgendaItemGuestMapper, AgendaItemGuest> 
        implements AgendaItemGuestService {
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveItemGuests(Long itemId, List<Long> guestIds) {
        // 先删除该环节的所有嘉宾关联
        LambdaQueryWrapper<AgendaItemGuest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgendaItemGuest::getItemId, itemId);
        this.remove(wrapper);
        
        // 如果有新的嘉宾，批量插入
        if (guestIds != null && !guestIds.isEmpty()) {
            List<AgendaItemGuest> relations = guestIds.stream()
                .map(guestId -> {
                    AgendaItemGuest relation = new AgendaItemGuest();
                    relation.setItemId(itemId);
                    relation.setGuestId(guestId);
                    return relation;
                })
                .collect(Collectors.toList());
            this.saveBatch(relations);
        }
    }
    
    @Override
    public List<Long> getGuestIdsByItemId(Long itemId) {
        LambdaQueryWrapper<AgendaItemGuest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgendaItemGuest::getItemId, itemId);
        return this.list(wrapper).stream()
            .map(AgendaItemGuest::getGuestId)
            .collect(Collectors.toList());
    }
}
