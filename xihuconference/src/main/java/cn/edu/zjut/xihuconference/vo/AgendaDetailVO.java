package cn.edu.zjut.xihuconference.vo;

import cn.edu.zjut.xihuconference.entity.AgendaItem;
import cn.edu.zjut.xihuconference.entity.ConferenceAgenda;
import cn.edu.zjut.xihuconference.entity.Guest;
import lombok.Data;
import java.util.List;

/**
 * 议程详情VO(包含日程项和嘉宾)
 */
@Data
public class AgendaDetailVO extends ConferenceAgenda {
    private List<AgendaItemWithGuestsVO> items;
    
    /**
     * 当前用户是否已订阅
     */
    private Boolean isSubscribed;
}
