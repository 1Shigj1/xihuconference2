package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Post;
import cn.edu.zjut.xihuconference.vo.PostFeedVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 帖子Service接口
 */
public interface PostService extends IService<Post> {
    
    /**
     * 获取帖子Feed流
     * @param current 当前页
     * @param size 每页大小
     * @param conferenceId 大会ID
     * @param topicId 话题ID(可选)
     * @param userId 当前用户ID(用于判断点赞状态)
     * @return 帖子Feed分页
     */
    Page<PostFeedVO> getFeed(Long current, Long size, Long conferenceId, Long topicId, Long userId);
    
    /**
     * 获取帖子详情
     * @param postId 帖子ID
     * @param userId 当前用户ID(用于判断点赞状态)
     * @return 帖子详情
     */
    PostFeedVO getPostDetail(Long postId, Long userId);
    
    /**
     * 获取用户的帖子列表
     * @param userId 用户ID
     * @return 用户帖子列表
     */
    java.util.List<PostFeedVO> getUserPosts(Long userId);
}
