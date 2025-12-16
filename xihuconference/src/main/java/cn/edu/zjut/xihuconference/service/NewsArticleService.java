package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.NewsArticle;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 新闻Service接口
 */
public interface NewsArticleService extends IService<NewsArticle> {
    
    /**
     * 分页查询新闻列表
     */
    Page<NewsArticle> pageList(Long current, Long size, Long conferenceId, String title);
}
