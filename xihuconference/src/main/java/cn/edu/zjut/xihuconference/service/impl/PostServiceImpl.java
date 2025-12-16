package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.*;
import cn.edu.zjut.xihuconference.mapper.PostMapper;
import cn.edu.zjut.xihuconference.service.*;
import cn.edu.zjut.xihuconference.vo.PostFeedVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 帖子Service实现类
 */
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> 
        implements PostService {

    @Autowired
    private UserService userService;
    
    @Autowired
    private NewsArticleService newsArticleService;
    
    @Autowired
    private ActivityService activityService;
    
    @Autowired
    private LiveReplayService liveService;
    
    @Autowired
    private LiveConcurrentService liveConcurrentService;
    
    @Autowired
    private InteractionLogService interactionLogService;
    
    @Autowired
    private CommentService commentService;

    @Override
    public Page<PostFeedVO> getFeed(Long current, Long size, Long conferenceId, Long topicId, Long userId) {
        // 1. 查询帖子列表
        Page<Post> page = new Page<>(current, size);
        Page<Post> postPage = this.lambdaQuery()
                .eq(Post::getConferenceId, conferenceId)
                .eq(topicId != null, Post::getTopicId, topicId)
                .orderByDesc(Post::getCreateTime)
                .page(page);
        
        // 2. 组装VO
        List<PostFeedVO> voList = postPage.getRecords().stream().map(post -> {
            PostFeedVO vo = new PostFeedVO();
            BeanUtils.copyProperties(post, vo);
            
            // 解析图片列表
            if (post.getImages() != null && !post.getImages().isEmpty()) {
                vo.setImageList(java.util.Arrays.asList(post.getImages().split(",")));
            }
            
            // 查询作者信息
            User author = userService.getById(post.getUserId());
            if (author != null) {
                vo.setAuthorName(author.getNickname());
                vo.setAuthorAvatar(author.getAvatarUrl());
            }
            
            // 如果是转发,查询引用数据
            if (post.getIsRepost() && post.getRefType() != null && post.getRefId() != null) {
                Map<String, Object> refData = new HashMap<>();
                
                switch (post.getRefType()) {
                    case "post":
                        Post refPost = this.getById(post.getRefId());
                        if (refPost != null) {
                            refData.put("title", refPost.getTitle());
                            refData.put("content", refPost.getContent());
                            // 查询原帖子作者
                            User refAuthor = userService.getById(refPost.getUserId());
                            if (refAuthor != null) {
                                refData.put("authorName", refAuthor.getNickname());
                                refData.put("authorAvatar", refAuthor.getAvatarUrl());
                            }
                            // 解析图片
                            if (refPost.getImages() != null && !refPost.getImages().isEmpty()) {
                                refData.put("images", java.util.Arrays.asList(refPost.getImages().split(",")));
                            }
                        }
                        break;
                        
                    case "NEWS":
                        NewsArticle news = newsArticleService.getById(post.getRefId());
                        if (news != null) {
                            refData.put("title", news.getTitle());
                            refData.put("coverImg", news.getCoverImg());
                            refData.put("publisher", news.getPublisher());
                        }
                        break;
                        
                    case "ACTIVITY":
                        Activity activity = activityService.getById(post.getRefId());
                        if (activity != null) {
                            refData.put("title", activity.getTitle());
                            refData.put("startTime", activity.getStartTime());
                            refData.put("endTime", activity.getEndTime());
                            refData.put("category", activity.getCategory());
                            refData.put("maxParticipants", activity.getMaxParticipants());
                            refData.put("description", activity.getDescription());
                            refData.put("isPaid", activity.getIsPaid());
                            refData.put("price", activity.getPrice());
                        }
                        break;
                        
                    case "LIVE":
                        LiveReplay live = liveService.getById(post.getRefId());
                        if (live != null) {
                            refData.put("title", live.getTitle());
                            refData.put("startTime", live.getStartTime());
                            refData.put("endTime", live.getEndTime());
                            refData.put("viewCount", live.getViewCount());
                            refData.put("status", live.getStatus());
                            
                            // 如果是直播中，返回实时在线人数
                            if (live.getStatus() != null && live.getStatus() == 1) {
                                try {
                                    Map<String, Object> stats = liveConcurrentService.getLiveStatistics(live.getId());
                                    Long onlineCount = (Long) stats.getOrDefault("onlineCount", 0L);
                                    refData.put("onlineCount", onlineCount.intValue());
                                } catch (Exception e) {
                                    refData.put("onlineCount", 0);
                                }
                            }
                        }
                        break;
                        
                    default:
                        break;
                }
                
                vo.setRefData(refData);
            }
            
            // 查询互动数据
            vo.setLikeCount(interactionLogService.countByTarget("POST", post.getId(), "LIKE"));
            vo.setCommentCount(commentService.countByTarget("POST", post.getId()));
            
            // 查询当前用户是否已点赞
            if (userId != null) {
                vo.setIsLiked(interactionLogService.hasInteraction(userId, "POST", post.getId(), "LIKE"));
            }
            
            return vo;
        }).collect(Collectors.toList());
        
        // 3. 组装分页结果
        Page<PostFeedVO> result = new Page<>(current, size, postPage.getTotal());
        result.setRecords(voList);
        
        return result;
    }

    @Override
    public PostFeedVO getPostDetail(Long postId, Long userId) {
        Post post = this.getById(postId);
        if (post == null) {
            return null;
        }
        
        PostFeedVO vo = new PostFeedVO();
        BeanUtils.copyProperties(post, vo);
        
        // 解析图片列表
        if (post.getImages() != null && !post.getImages().isEmpty()) {
            vo.setImageList(java.util.Arrays.asList(post.getImages().split(",")));
        }
        
        // 查询作者信息
        User author = userService.getById(post.getUserId());
        if (author != null) {
            vo.setAuthorName(author.getNickname());
            vo.setAuthorAvatar(author.getAvatarUrl());
        }
        
        // 如果是转发,查询引用数据
        if (post.getIsRepost() && post.getRefType() != null && post.getRefId() != null) {
            Map<String, Object> refData = new HashMap<>();
            
            switch (post.getRefType()) {
                case "post":
                    Post refPost = this.getById(post.getRefId());
                    if (refPost != null) {
                        refData.put("title", refPost.getTitle());
                        refData.put("content", refPost.getContent());
                        // 查询原帖子作者
                        User refAuthor = userService.getById(refPost.getUserId());
                        if (refAuthor != null) {
                            refData.put("authorName", refAuthor.getNickname());
                            refData.put("authorAvatar", refAuthor.getAvatarUrl());
                        }
                        // 解析图片
                        if (refPost.getImages() != null && !refPost.getImages().isEmpty()) {
                            refData.put("images", java.util.Arrays.asList(refPost.getImages().split(",")));
                        }
                    }
                    break;
                    
                case "NEWS":
                    NewsArticle news = newsArticleService.getById(post.getRefId());
                    if (news != null) {
                        refData.put("title", news.getTitle());
                        refData.put("coverImg", news.getCoverImg());
                        refData.put("publisher", news.getPublisher());
                    }
                    break;
                    
                case "ACTIVITY":
                    Activity activity = activityService.getById(post.getRefId());
                    if (activity != null) {
                        refData.put("title", activity.getTitle());
                        refData.put("startTime", activity.getStartTime());
                        refData.put("endTime", activity.getEndTime());
                        refData.put("category", activity.getCategory());
                        refData.put("maxParticipants", activity.getMaxParticipants());
                        refData.put("description", activity.getDescription());
                        refData.put("isPaid", activity.getIsPaid());
                        refData.put("price", activity.getPrice());
                    }
                    break;
                    
                case "LIVE":
                    LiveReplay live = liveService.getById(post.getRefId());
                    if (live != null) {
                        refData.put("title", live.getTitle());
                        refData.put("startTime", live.getStartTime());
                        refData.put("endTime", live.getEndTime());
                        refData.put("viewCount", live.getViewCount());
                        refData.put("status", live.getStatus());
                        
                        // 如果是直播中，返回实时在线人数
                        if (live.getStatus() != null && live.getStatus() == 1) {
                            try {
                                Map<String, Object> stats = liveConcurrentService.getLiveStatistics(live.getId());
                                Long onlineCount = (Long) stats.getOrDefault("onlineCount", 0L);
                                refData.put("onlineCount", onlineCount.intValue());
                            } catch (Exception e) {
                                refData.put("onlineCount", 0);
                            }
                        }
                    }
                    break;
                    
                default:
                    break;
            }
            
            vo.setRefData(refData);
        }
        
        // 查询互动数据
        vo.setLikeCount(interactionLogService.countByTarget("POST", post.getId(), "LIKE"));
        vo.setCommentCount(commentService.countByTarget("POST", post.getId()));
        
        // 查询当前用户是否已点赞
        if (userId != null) {
            vo.setIsLiked(interactionLogService.hasInteraction(userId, "POST", post.getId(), "LIKE"));
        }
        
        return vo;
    }
    
    @Override
    public List<PostFeedVO> getUserPosts(Long userId) {
        // 查询用户的所有帖子
        List<Post> posts = this.lambdaQuery()
                .eq(Post::getUserId, userId)
                .orderByDesc(Post::getCreateTime)
                .list();
        
        // 转换为VO
        return posts.stream().map(post -> {
            PostFeedVO vo = new PostFeedVO();
            BeanUtils.copyProperties(post, vo);
            
            // 填充用户信息
            User user = userService.getById(post.getUserId());
            if (user != null) {
                vo.setAuthorName(user.getNickname());
                vo.setAuthorAvatar(user.getAvatarUrl());
            }
            
            // 查询互动数据
            vo.setLikeCount(interactionLogService.countByTarget("POST", post.getId(), "LIKE"));
            vo.setCommentCount(commentService.countByTarget("POST", post.getId()));
            vo.setIsLiked(interactionLogService.hasInteraction(userId, "POST", post.getId(), "LIKE"));
            
            return vo;
        }).collect(Collectors.toList());
    }
}
