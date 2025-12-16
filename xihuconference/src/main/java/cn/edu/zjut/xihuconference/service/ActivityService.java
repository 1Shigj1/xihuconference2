package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Activity;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Map;

/**
 * 活动Service接口
 */
public interface ActivityService extends IService<Activity> {
    
    /**
     * 分页查询活动列表
     */
    Page<Activity> pageList(Long current, Long size, Long conferenceId, String category, Integer status);
    
    /**
     * 获取活动综合统计数据
     * @param activityId 活动ID
     * @return 统计数据，如果活动不存在返回null
     */
    Map<String, Object> getActivityStatistics(Long activityId);
}
