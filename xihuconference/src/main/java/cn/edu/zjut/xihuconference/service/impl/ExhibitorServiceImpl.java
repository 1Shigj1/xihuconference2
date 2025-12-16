package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Exhibitor;
import cn.edu.zjut.xihuconference.mapper.ExhibitorMapper;
import cn.edu.zjut.xihuconference.service.ExhibitorService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 展商Service实现
 */
@Service
public class ExhibitorServiceImpl extends ServiceImpl<ExhibitorMapper, Exhibitor> implements ExhibitorService {
    
    @Override
    public Page<Exhibitor> pageList(Long current, Long size, Long conferenceId, String name) {
        Page<Exhibitor> page = new Page<>(current, size);
        LambdaQueryWrapper<Exhibitor> queryWrapper = new LambdaQueryWrapper<>();
        
        if (conferenceId != null) {
            queryWrapper.eq(Exhibitor::getConferenceId, conferenceId);
        }
        if (name != null && !name.isEmpty()) {
            queryWrapper.like(Exhibitor::getName, name);
        }
        
        return this.page(page, queryWrapper);
    }
}
