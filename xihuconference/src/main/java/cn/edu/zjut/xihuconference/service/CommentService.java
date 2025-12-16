package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Comment;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 评论Service接口
 */
public interface CommentService extends IService<Comment> {
    
    /**
     * 获取评论列表
     * @param targetType 目标类型(POST/ACTIVITY/LIVE)
     * @param targetId 目标ID
     * @return 评论列表
     */
    List<Comment> getComments(String targetType, Long targetId);
    
    /**
     * 统计评论数量
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @return 数量
     */
    long countByTarget(String targetType, Long targetId);
    
    /**
     * 删除评论及其所有回复（级联删除）
     * @param commentId 评论ID
     * @return 是否删除成功
     */
    boolean deleteCommentWithReplies(Long commentId);
}
