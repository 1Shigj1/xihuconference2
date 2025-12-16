package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.vo.AgendaDetailVO;
import cn.edu.zjut.xihuconference.vo.AgendaItemWithGuestsVO;
import cn.edu.zjut.xihuconference.vo.AgendaListVO;
import cn.edu.zjut.xihuconference.entity.*;
import cn.edu.zjut.xihuconference.mapper.ConferenceAgendaMapper;
import cn.edu.zjut.xihuconference.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 议程Service实现类
 */
@Service
public class ConferenceAgendaServiceImpl extends ServiceImpl<ConferenceAgendaMapper, ConferenceAgenda> 
        implements ConferenceAgendaService {

    @Autowired
    private AgendaItemService agendaItemService;
    
    @Autowired
    private GuestService guestService;
    
    @Autowired
    private UserAgendaSubscriptionService subscriptionService;
    
    @Autowired
    private VenueService venueService;

    @Override
    public List<AgendaListVO> getAgendaList(Long conferenceId, LocalDate agendaDate) {
        List<ConferenceAgenda> agendas = this.lambdaQuery()
                .eq(ConferenceAgenda::getConferenceId, conferenceId)
                .eq(agendaDate != null, ConferenceAgenda::getAgendaDate, agendaDate)
                .orderByAsc(ConferenceAgenda::getAgendaDate)
                .orderByAsc(ConferenceAgenda::getStartTime)
                .list();
        
        // 转换为VO并添加订阅人数和场馆名称
        return agendas.stream().map(agenda -> {
            AgendaListVO vo = new AgendaListVO();
            BeanUtils.copyProperties(agenda, vo);
            
            // 统计订阅人数
            long count = subscriptionService.lambdaQuery()
                    .eq(UserAgendaSubscription::getAgendaId, agenda.getId())
                    .count();
            vo.setSubscriptionCount((int) count);
            
            // 获取场馆名称
            if (agenda.getVenueId() != null) {
                Venue venue = venueService.getById(agenda.getVenueId());
                if (venue != null) {
                    vo.setVenueName(venue.getName());
                }
            }
            
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public AgendaDetailVO getAgendaDetail(Long id, Long userId) {
        // 1. 查询议程基本信息
        ConferenceAgenda agenda = this.getById(id);
        if (agenda == null) {
            throw new RuntimeException("议程不存在");
        }
        
        // 2. 查询该议程的所有日程项
        List<AgendaItem> items = agendaItemService.lambdaQuery()
                .eq(AgendaItem::getAgendaId, id)
                .orderByAsc(AgendaItem::getSortOrder)
                .orderByAsc(AgendaItem::getStartTime)
                .list();
        
        // 3. 为每个日程项查询关联的嘉宾
        List<AgendaItemWithGuestsVO> itemVOList = items.stream().map(item -> {
            AgendaItemWithGuestsVO vo = new AgendaItemWithGuestsVO();
            BeanUtils.copyProperties(item, vo);
            
            // 查询该日程项的嘉宾
            List<Guest> guests = guestService.getGuestsByItemId(item.getId());
            vo.setGuests(guests);
            
            return vo;
        }).collect(Collectors.toList());
        
        // 4. 组装最终VO
        AgendaDetailVO vo = new AgendaDetailVO();
        BeanUtils.copyProperties(agenda, vo);
        vo.setItems(itemVOList);
        
        // 5. 查询用户订阅状态
        if (userId != null) {
            boolean isSubscribed = subscriptionService.lambdaQuery()
                    .eq(UserAgendaSubscription::getUserId, userId)
                    .eq(UserAgendaSubscription::getAgendaId, id)
                    .exists();
            vo.setIsSubscribed(isSubscribed);
        }
        
        return vo;
    }
}
