package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.HighlightGallery;
import cn.edu.zjut.xihuconference.service.HighlightGalleryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 精彩瞬间媒体库Controller
 */
@RestController
@RequestMapping("/api/media")
@CrossOrigin
public class MediaController {

    @Autowired
    private HighlightGalleryService galleryService;

    /**
     * 获取媒体库列表
     */
    @GetMapping("/gallery")
    public Result<List<HighlightGallery>> getGallery(
            @RequestParam Long conferenceId,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) Boolean isRecommend) {
        
        List<HighlightGallery> list = galleryService.lambdaQuery()
                .eq(HighlightGallery::getConferenceId, conferenceId)
                .eq(mediaType != null, HighlightGallery::getMediaType, mediaType)
                .eq(isRecommend != null, HighlightGallery::getIsRecommend, isRecommend)
                .orderByDesc(HighlightGallery::getCreateTime)
                .list();
        
        return Result.success(list);
    }

    /**
     * 获取媒体详情
     */
    @GetMapping("/{id}")
    public Result<HighlightGallery> getById(@PathVariable Long id) {
        HighlightGallery media = galleryService.getById(id);
        return Result.success(media);
    }
}
