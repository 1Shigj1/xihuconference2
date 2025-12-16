package cn.edu.zjut.xihuconference.mapper;

import cn.edu.zjut.xihuconference.entity.InteractionLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 互动记录Mapper接口
 */
@Mapper
public interface InteractionLogMapper extends BaseMapper<InteractionLog> {
}
