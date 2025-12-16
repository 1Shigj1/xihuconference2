package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.AgendaItem;
import cn.edu.zjut.xihuconference.mapper.AgendaItemMapper;
import cn.edu.zjut.xihuconference.service.AgendaItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 日程细项Service实现类
 */
@Service
public class AgendaItemServiceImpl extends ServiceImpl<AgendaItemMapper, AgendaItem> 
        implements AgendaItemService {
}
