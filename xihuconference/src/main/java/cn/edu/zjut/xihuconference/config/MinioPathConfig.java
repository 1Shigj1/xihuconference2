package cn.edu.zjut.xihuconference.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 存储路径配置
 * 统一管理所有文件的存储路径结构
 */
@Configuration
@ConfigurationProperties(prefix = "minio")
@Data
public class MinioPathConfig {
    
    /**
     * MinIO 服务端点（内网地址，用于上传）
     */
    private String endpoint;
    
    /**
     * MinIO 公网访问端点（用于生成前端访问URL）
     */
    private String publicEndpoint;
    
    /**
     * 访问密钥
     */
    private String accessKey;
    
    /**
     * 密钥
     */
    private String secretKey;
    
    /**
     * 桶名称
     */
    private String bucketName;
    
    // ========================================
    // 文件存储路径常量（统一管理）
    // 根据实际 MinIO 目录结构配置
    // ========================================
    
    /**
     * 活动相关文件目录
     */
    public static final String ACTIVITIES_PATH = "activities";
    
    /**
     * 社区内容目录
     */
    public static final String COMMUNITY_PATH = "community";
    
    /**
     * 历届大会图片目录
     */
    public static final String CONFERENCE_IMAGE_PATH = "conference/images";
    
    /**
     * 历届大会视频目录
     */
    public static final String CONFERENCE_VIDEO_PATH = "conference/videos";
    
    /**
     * 展商简介图片目录
     */
    public static final String EXHIBITOR_INTRO_IMAGE_PATH = "exhibitors/images/intro";
    
    /**
     * 展商Logo目录
     */
    public static final String EXHIBITOR_LOGO_PATH = "exhibitors/images/logo";
    
    /**
     * 展商视频目录
     */
    public static final String EXHIBITOR_VIDEO_PATH = "exhibitors/videos";
    
    /**
     * 嘉宾相关目录
     */
    public static final String GUESTS_PATH = "guests";
    
    /**
     * 资料图片目录
     */
    public static final String MATERIAL_IMAGE_PATH = "materials/images";
    
    /**
     * 资料PDF目录（book和ppt）
     */
    public static final String MATERIAL_PDF_PATH = "materials/pdf";
    
    /**
     * 新闻文章目录（里面包含图片）
     */
    public static final String NEWS_ARTICLE_PATH = "news/articles";
    
    /**
     * 精彩图片目录
     */
    public static final String NEWS_IMAGE_PATH = "news/images";
    
    /**
     * 精彩视频目录
     */
    public static final String NEWS_VIDEO_PATH = "news/videos";
    
    /**
     * 奖品相关目录
     */
    public static final String PRIZES_PATH = "prizes";
    
    /**
     * 产品目录
     */
    public static final String PRODUCTS_PATH = "products";
    
    /**
     * 回放封面图片目录
     */
    public static final String REPLAY_IMAGE_PATH = "replays/images";
    
    /**
     * 回放视频根目录
     */
    public static final String REPLAY_VIDEO_PATH = "replays/videos";
    
    /**
     * 用户头像目录
     */
    public static final String USER_AVATAR_PATH = "users/avatars";
    
    /**
     * 用户人脸识别图片目录
     */
    public static final String USER_FACE_PATH = "users/faces";
    
    /**
     * 场馆图片目录
     */
    public static final String VENUES_PATH = "venues";
    
    /**
     * 社区帖子图片目录
     */
    public static final String POST_IMAGE_PATH = "community/posts";
    
    /**
     * 海报生成目录
     */
    public static final String POSTER_PATH = "posters";
    
    /**
     * 临时文件目录
     */
    public static final String TEMP_PATH = "temp";
    
    // ========================================
    // 辅助方法
    // ========================================
    
    /**
     * 构建完整的文件访问URL（使用公网地址）
     * @param objectName 对象名称（包含路径，如 "live/replays/video.mp4"）
     * @return 完整的访问URL
     */
    public String buildPublicUrl(String objectName) {
        return String.format("%s/%s/%s", publicEndpoint, bucketName, objectName);
    }
    
    /**
     * 构建完整的文件访问URL（使用内网地址）
     * @param objectName 对象名称（包含路径）
     * @return 完整的访问URL
     */
    public String buildInternalUrl(String objectName) {
        return String.format("%s/%s/%s", endpoint, bucketName, objectName);
    }
    
    /**
     * 从完整URL中提取对象名称
     * @param fullUrl 完整URL
     * @return 对象名称
     */
    public String extractObjectName(String fullUrl) {
        if (fullUrl == null || fullUrl.isEmpty()) {
            return null;
        }
        
        // 移除端点和桶名称前缀
        String prefix1 = publicEndpoint + "/" + bucketName + "/";
        String prefix2 = endpoint + "/" + bucketName + "/";
        
        if (fullUrl.startsWith(prefix1)) {
            return fullUrl.substring(prefix1.length());
        } else if (fullUrl.startsWith(prefix2)) {
            return fullUrl.substring(prefix2.length());
        }
        
        return fullUrl;
    }
}
