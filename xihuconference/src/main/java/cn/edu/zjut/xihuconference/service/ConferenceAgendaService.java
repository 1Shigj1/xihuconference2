package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.ConferenceAgenda;
import cn.edu.zjut.xihuconference.vo.AgendaDetailVO;
import cn.edu.zjut.xihuconference.vo.AgendaListVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDate;
import java.util.List;

/**
 * 议程Service接口
 */
public interface ConferenceAgendaService extends IService<ConferenceAgenda> {
    
    /**
     * 查询议程列表（带订阅人数）
     * @param conferenceId 大会ID
     * @param agendaDate 日期(可选)
     * @return 议程列表
     */
    List<AgendaListVO> getAgendaList(Long conferenceId, LocalDate agendaDate);
    
    /**
     * 获取议程详情(含日程项和嘉宾)
     * @param id 议程ID
     * @param userId 用户ID(用于查询订阅状态,可选)
     * @return 议程详情VO
     */
    AgendaDetailVO getAgendaDetail(Long id, Long userId);
}
