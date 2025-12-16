package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.NewsArticle;
import cn.edu.zjut.xihuconference.mapper.NewsArticleMapper;
import cn.edu.zjut.xihuconference.service.NewsArticleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 新闻Service实现
 */
@Service
public class NewsArticleServiceImpl extends ServiceImpl<NewsArticleMapper, NewsArticle> implements NewsArticleService {
    
    @Override
    public Page<NewsArticle> pageList(Long current, Long size, Long conferenceId, String title) {
        Page<NewsArticle> page = new Page<>(current, size);
        LambdaQueryWrapper<NewsArticle> queryWrapper = new LambdaQueryWrapper<>();
        
        if (conferenceId != null) {
            queryWrapper.eq(NewsArticle::getConferenceId, conferenceId);
        }
        if (title != null && !title.isEmpty()) {
            queryWrapper.like(NewsArticle::getTitle, title);
        }
        
        queryWrapper.orderByDesc(NewsArticle::getPublishDate);
        return this.page(page, queryWrapper);
    }
}
