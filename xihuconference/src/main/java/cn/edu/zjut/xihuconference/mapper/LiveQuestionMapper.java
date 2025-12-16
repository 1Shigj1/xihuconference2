package cn.edu.zjut.xihuconference.mapper;

import cn.edu.zjut.xihuconference.entity.LiveQuestion;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LiveQuestionMapper extends BaseMapper<LiveQuestion> {
    
    @Select("SELECT q.*, u.nickname as userNickname, u.avatar_url as userAvatar " +
            "FROM live_questions q " +
            "LEFT JOIN users u ON q.user_id = u.id " +
            "WHERE q.live_id = #{liveId} " +
            "ORDER BY q.create_time DESC")
    List<LiveQuestion> selectByActivityId(@Param("liveId") Long liveId);
}