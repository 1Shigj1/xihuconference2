package cn.edu.zjut.xihuconference.mapper;

import cn.edu.zjut.xihuconference.entity.Guest;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 嘉宾Mapper接口
 */
@Mapper
public interface GuestMapper extends BaseMapper<Guest> {
    
    /**
     * 根据日程细项ID查询嘉宾列表(通过关联表)
     */
    @Select("SELECT g.* FROM guests g " +
            "INNER JOIN agenda_item_guests aig ON g.id = aig.guest_id " +
            "WHERE aig.item_id = #{itemId}")
    List<Guest> selectGuestsByItemId(Long itemId);
}
