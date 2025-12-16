package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Exhibitor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 展商Service接口
 */
public interface ExhibitorService extends IService<Exhibitor> {
    
    /**
     * 分页查询展商列表
     */
    Page<Exhibitor> pageList(Long current, Long size, Long conferenceId, String name);
}
