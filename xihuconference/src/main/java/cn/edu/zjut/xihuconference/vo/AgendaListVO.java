package cn.edu.zjut.xihuconference.vo;

import cn.edu.zjut.xihuconference.entity.ConferenceAgenda;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 议程列表VO（包含订阅人数）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AgendaListVO extends ConferenceAgenda {
    
    /**
     * 订阅人数
     */
    private Integer subscriptionCount;
    
    /**
     * 场馆名称
     */
    private String venueName;
}
