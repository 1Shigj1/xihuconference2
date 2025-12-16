package cn.edu.zjut.xihuconference.vo;

import cn.edu.zjut.xihuconference.entity.Post;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 帖子Feed VO(包含转发引用数据)
 */
@Data
public class PostFeedVO extends Post {
    private String authorName; // 作者昵称
    private String authorAvatar; // 作者头像
    private Long likeCount; // 点赞数
    private Long commentCount; // 评论数
    private Map<String, Object> refData; // 转发引用的数据(标题、封面等)
    private Boolean isLiked; // 当前用户是否点赞
    private List<String> imageList; // 图片列表（解析后）
}
