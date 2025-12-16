package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Topic;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Set;

/**
 * 话题Service接口
 */
public interface TopicService extends IService<Topic> {
    
    /**
     * 从文本中解析话题 (#话题名#)
     * @param content 文本内容
     * @return 话题列表
     */
    Set<String> parseTopics(String content);
    
    /**
     * 获取或创建话题
     * @param title 话题标题
     * @param conferenceId 大会ID
     * @return 话题ID
     */
    Long getOrCreateTopic(String title, Long conferenceId);
    
    /**
     * 增加话题热度
     * @param topicId 话题ID
     */
    void incrementViewCount(Long topicId);
    
    /**
     * 批量增加话题热度
     * @param topicIds 话题ID列表
     */
    void incrementViewCountBatch(List<Long> topicIds);
    
    /**
     * 获取热门话题
     * @param conferenceId 大会ID
     * @param limit 数量限制
     * @return 话题列表
     */
    List<Topic> getHotTopics(Long conferenceId, Integer limit);
}
