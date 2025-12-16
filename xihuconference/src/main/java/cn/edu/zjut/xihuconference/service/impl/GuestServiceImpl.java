package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Guest;
import cn.edu.zjut.xihuconference.mapper.GuestMapper;
import cn.edu.zjut.xihuconference.service.GuestService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 嘉宾Service实现类
 */
@Service
public class GuestServiceImpl extends ServiceImpl<GuestMapper, Guest> 
        implements GuestService {

    @Override
    public List<Guest> getGuestsByItemId(Long itemId) {
        return baseMapper.selectGuestsByItemId(itemId);
    }
}
