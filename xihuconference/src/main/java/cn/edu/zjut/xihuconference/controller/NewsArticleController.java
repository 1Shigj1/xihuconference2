package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.NewsArticle;
import cn.edu.zjut.xihuconference.service.NewsArticleService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 新闻管理Controller
 */
@RestController
@RequestMapping("/api/news")
@CrossOrigin
public class NewsArticleController {
    
    @Autowired
    private NewsArticleService newsArticleService;
    
    /**
     * 分页查询新闻列表
     */
    @GetMapping("/page")
    public Result<Page<NewsArticle>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long conferenceId,
            @RequestParam(required = false) String title) {
        Page<NewsArticle> page = newsArticleService.pageList(current, size, conferenceId, title);
        return Result.success(page);
    }
    
    /**
     * 查询所有新闻
     */
    @GetMapping("/list")
    public Result<List<NewsArticle>> list(@RequestParam(required = false) Long conferenceId) {
        List<NewsArticle> list;
        if (conferenceId != null) {
            list = newsArticleService.lambdaQuery()
                    .eq(NewsArticle::getConferenceId, conferenceId)
                    .orderByDesc(NewsArticle::getPublishDate)
                    .list();
        } else {
            list = newsArticleService.list();
        }
        return Result.success(list);
    }
    
    /**
     * 根据ID查询新闻
     */
    @GetMapping("/{id}")
    public Result<NewsArticle> getById(@PathVariable Long id) {
        NewsArticle newsArticle = newsArticleService.getById(id);
        if (newsArticle != null) {
            // 增加浏览量
            newsArticle.setViewCount(newsArticle.getViewCount() + 1);
            newsArticleService.updateById(newsArticle);
            return Result.success(newsArticle);
        }
        return Result.error("新闻不存在");
    }
    
    /**
     * 新增新闻
     */
    @PostMapping
    public Result<String> add(@RequestBody NewsArticle newsArticle) {
        boolean success = newsArticleService.save(newsArticle);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }
    
    /**
     * 修改新闻
     */
    @PutMapping
    public Result<String> update(@RequestBody NewsArticle newsArticle) {
        boolean success = newsArticleService.updateById(newsArticle);
        if (success) {
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }
    
    /**
     * 删除新闻
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = newsArticleService.removeById(id);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
}
