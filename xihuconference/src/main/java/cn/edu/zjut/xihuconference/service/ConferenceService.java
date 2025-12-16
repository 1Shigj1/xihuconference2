package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Conference;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 大会Service接口
 */
public interface ConferenceService extends IService<Conference> {
    
    /**
     * 分页查询大会列表
     */
    Page<Conference> pageList(Long current, Long size, String name, Integer year);
}
