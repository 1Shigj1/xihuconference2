package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.dto.PosterRequest;

/**
 * 海报生成服务
 */
public interface PosterService {
    
    /**
     * 生成活动海报
     * @param request 海报请求
     * @return 海报图片URL
     */
    String generatePoster(PosterRequest request);
}
