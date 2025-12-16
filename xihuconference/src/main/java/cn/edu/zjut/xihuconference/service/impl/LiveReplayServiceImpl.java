package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.LiveReplay;
import cn.edu.zjut.xihuconference.mapper.LiveReplayMapper;
import cn.edu.zjut.xihuconference.service.LiveReplayService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 直播回放Service实现类
 */
@Service
public class LiveReplayServiceImpl extends ServiceImpl<LiveReplayMapper, LiveReplay> 
        implements LiveReplayService {
}
