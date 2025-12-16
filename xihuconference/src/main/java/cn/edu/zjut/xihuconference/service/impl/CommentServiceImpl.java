package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Comment;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.CommentMapper;
import cn.edu.zjut.xihuconference.service.CommentService;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 评论Service实现类
 */
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> 
        implements CommentService {

    @Autowired
    private UserService userService;

    @Override
    public List<Comment> getComments(String targetType, Long targetId) {
        // 1. 查询所有评论 (包含用户信息)
        List<Comment> allComments = baseMapper.selectCommentsWithUser(targetType, targetId);

        if (allComments.isEmpty()) {
            return allComments;
        }

        // 1.1 检查并补全用户信息 (防止Mapper映射失败)
        Set<Long> missingUserIds = allComments.stream()
                .filter(c -> c.getUserNickname() == null)
                .map(Comment::getUserId)
                .collect(Collectors.toSet());

        if (!missingUserIds.isEmpty()) {
            List<User> users = userService.listByIds(missingUserIds);
            if (users != null && !users.isEmpty()) {
                Map<Long, User> userMap = users.stream()
                        .collect(Collectors.toMap(User::getId, u -> u));
                for (Comment c : allComments) {
                    if (c.getUserNickname() == null && userMap.containsKey(c.getUserId())) {
                        User u = userMap.get(c.getUserId());
                        c.setUserNickname(u.getNickname());
                        c.setUserAvatar(u.getAvatarUrl());
                    }
                }
            }
        }

        // 2. 构建评论树
        List<Comment> rootComments = new ArrayList<>();
        Map<Long, Comment> commentMap = new HashMap<>();

        // 第一遍：存入Map
        for (Comment comment : allComments) {
            comment.setReplies(new ArrayList<>());
            commentMap.put(comment.getId(), comment);
        }

        // 第二遍：构建树形结构
        for (Comment comment : allComments) {
            Long parentId = comment.getParentId();
            if (parentId == null || parentId == 0) {
                rootComments.add(comment);
            } else {
                Comment parent = commentMap.get(parentId);
                if (parent != null) {
                    // 设置回复目标用户昵称 (只要有父评论，就设置)
                    comment.setReplyToUser(parent.getUserNickname());

                    // 寻找根评论
                    Comment root = parent;
                    while (root.getParentId() != null && root.getParentId() != 0) {
                        Comment ancestor = commentMap.get(root.getParentId());
                        if (ancestor == null) break;
                        root = ancestor;
                    }
                    
                    // 将评论添加到根评论的回复列表中
                    root.getReplies().add(comment);
                } else {
                    // 父评论不存在（可能被删除），作为根评论显示
                    rootComments.add(comment);
                }
            }
        }

        // 对子评论进行排序（按时间正序）
        for (Comment root : rootComments) {
            if (!root.getReplies().isEmpty()) {
                root.getReplies().sort(Comparator.comparing(Comment::getCreateTime));
            }
        }

        return rootComments;
    }

    @Override
    public long countByTarget(String targetType, Long targetId) {
        return this.lambdaQuery()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .count();
    }
    
    @Override
    public boolean deleteCommentWithReplies(Long commentId) {
        // 1. 查询该评论的所有直接和间接回复
        List<Long> idsToDelete = new ArrayList<>();
        idsToDelete.add(commentId);
        
        // 递归查找所有子评论
        collectChildCommentIds(commentId, idsToDelete);
        
        // 2. 批量删除所有评论
        if (!idsToDelete.isEmpty()) {
            return this.removeByIds(idsToDelete);
        }
        
        return false;
    }
    
    /**
     * 递归收集所有子评论ID
     */
    private void collectChildCommentIds(Long parentId, List<Long> idsToDelete) {
        // 查询所有以 parentId 为父评论的评论
        List<Comment> children = this.lambdaQuery()
                .eq(Comment::getParentId, parentId)
                .list();
        
        for (Comment child : children) {
            idsToDelete.add(child.getId());
            // 递归查找该评论的回复
            collectChildCommentIds(child.getId(), idsToDelete);
        }
    }
}
