package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Conference;
import cn.edu.zjut.xihuconference.mapper.ConferenceMapper;
import cn.edu.zjut.xihuconference.service.ConferenceService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 大会Service实现
 */
@Service
public class ConferenceServiceImpl extends ServiceImpl<ConferenceMapper, Conference> implements ConferenceService {
    
    @Override
    public Page<Conference> pageList(Long current, Long size, String name, Integer year) {
        Page<Conference> page = new Page<>(current, size);
        LambdaQueryWrapper<Conference> queryWrapper = new LambdaQueryWrapper<>();
        
        if (name != null && !name.isEmpty()) {
            queryWrapper.like(Conference::getName, name);
        }
        if (year != null) {
            queryWrapper.eq(Conference::getYear, year);
        }
        
        queryWrapper.orderByDesc(Conference::getCreateTime);
        return this.page(page, queryWrapper);
    }
}
