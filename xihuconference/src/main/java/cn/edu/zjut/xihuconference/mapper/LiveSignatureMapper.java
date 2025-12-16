package cn.edu.zjut.xihuconference.mapper;

import cn.edu.zjut.xihuconference.entity.LiveSignature;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LiveSignatureMapper extends BaseMapper<LiveSignature> {
    
    @Select("SELECT s.*, u.nickname as userNickname, u.avatar_url as userAvatar " +
            "FROM live_signatures s " +
            "LEFT JOIN users u ON s.user_id = u.id " +
            "WHERE s.live_id = #{liveId} " +
            "ORDER BY s.create_time DESC")
    List<LiveSignature> selectByActivityId(@Param("liveId") Long liveId);
}