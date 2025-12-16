package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.ConferenceGuide;
import cn.edu.zjut.xihuconference.mapper.ConferenceGuideMapper;
import cn.edu.zjut.xihuconference.service.ConferenceGuideService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 参会指南Service实现类
 */
@Service
public class ConferenceGuideServiceImpl extends ServiceImpl<ConferenceGuideMapper, ConferenceGuide> 
        implements ConferenceGuideService {
}
