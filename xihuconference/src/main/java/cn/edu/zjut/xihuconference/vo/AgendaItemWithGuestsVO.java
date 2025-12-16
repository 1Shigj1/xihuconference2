package cn.edu.zjut.xihuconference.vo;

import cn.edu.zjut.xihuconference.entity.AgendaItem;
import cn.edu.zjut.xihuconference.entity.Guest;
import lombok.Data;
import java.util.List;

/**
 * 日程项(含嘉宾)VO
 */
@Data
public class AgendaItemWithGuestsVO extends AgendaItem {
    private List<Guest> guests;
}
