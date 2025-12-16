package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Topic;
import cn.edu.zjut.xihuconference.mapper.TopicMapper;
import cn.edu.zjut.xihuconference.service.TopicService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 话题Service实现类
 */
@Service
public class TopicServiceImpl extends ServiceImpl<TopicMapper, Topic> 
        implements TopicService {
    
    // 话题正则表达式: #内容#
    private static final Pattern TOPIC_PATTERN = Pattern.compile("#([^#\\s]{1,20})#");
    
    @Override
    public Set<String> parseTopics(String content) {
        Set<String> topics = new LinkedHashSet<>();
        if (content == null || content.trim().isEmpty()) {
            return topics;
        }
        
        Matcher matcher = TOPIC_PATTERN.matcher(content);
        while (matcher.find()) {
            String topic = matcher.group(1).trim();
            if (!topic.isEmpty()) {
                topics.add(topic);
            }
        }
        
        return topics;
    }
    
    @Override
    @Transactional
    public Long getOrCreateTopic(String title, Long conferenceId) {
        // 查找是否已存在
        Topic existing = this.lambdaQuery()
                .eq(Topic::getTitle, title)
                .eq(Topic::getConferenceId, conferenceId)
                .one();
        
        if (existing != null) {
            return existing.getId();
        }
        
        // 创建新话题
        Topic topic = new Topic();
        topic.setTitle(title);
        topic.setConferenceId(conferenceId);
        topic.setViewCount(0);
        
        this.save(topic);
        return topic.getId();
    }
    
    @Override
    @Transactional
    public void incrementViewCount(Long topicId) {
        if (topicId == null) {
            return;
        }
        
        Topic topic = this.getById(topicId);
        if (topic != null) {
            int oldCount = topic.getViewCount() == null ? 0 : topic.getViewCount();
            int newCount = oldCount + 1;
            System.out.println("===== [TopicService] 话题热度更新，ID: " + topicId + ", 旧值: " + oldCount + ", 新值: " + newCount + " =====");
            topic.setViewCount(newCount);
            this.updateById(topic);
        }
    }
    
    @Override
    @Transactional
    public void incrementViewCountBatch(List<Long> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return;
        }
        
        for (Long topicId : topicIds) {
            incrementViewCount(topicId);
        }
    }
    
    @Override
    public List<Topic> getHotTopics(Long conferenceId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }
        
        return this.lambdaQuery()
                .eq(Topic::getConferenceId, conferenceId)
                .orderByDesc(Topic::getViewCount)
                .last("LIMIT " + limit)
                .list();
    }
}
