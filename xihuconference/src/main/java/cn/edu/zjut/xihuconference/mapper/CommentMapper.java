package cn.edu.zjut.xihuconference.mapper;

import cn.edu.zjut.xihuconference.entity.Comment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 评论Mapper接口
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 查询评论列表（包含用户信息）
     */
    @Select("SELECT c.*, u.nickname as userNickname, u.avatar_url as userAvatar " +
            "FROM comments c " +
            "LEFT JOIN users u ON c.user_id = u.id " +
            "WHERE c.target_type = #{targetType} AND c.target_id = #{targetId} " +
            "ORDER BY c.create_time DESC")
    List<Comment> selectCommentsWithUser(@Param("targetType") String targetType, @Param("targetId") Long targetId);
}
