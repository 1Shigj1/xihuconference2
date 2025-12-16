package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Venue;
import cn.edu.zjut.xihuconference.mapper.VenueMapper;
import cn.edu.zjut.xihuconference.service.VenueService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 场馆Service实现类
 */
@Service
public class VenueServiceImpl extends ServiceImpl<VenueMapper, Venue> 
        implements VenueService {
}
