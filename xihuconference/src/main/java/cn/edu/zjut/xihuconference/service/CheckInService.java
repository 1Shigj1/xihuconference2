package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Post;

/**
 * 打卡服务接口
 * 统一管理拍照打卡和直播转发打卡逻辑
 */
public interface CheckInService {
    
    /**
     * 拍照打卡（线下参会者）
     * @param userId 用户ID
     * @param conferenceId 大会ID
     * @param topicId 话题ID（如 #西湖论剑现场直击）
     * @param content 打卡文案
     * @param images 照片列表（JSON字符串）
     * @return 发布的帖子
     */
    Post photoCheckIn(Long userId, Long conferenceId, Long topicId, String content, String images);
    
    /**
     * 直播转发打卡（线上参会者）
     * @param userId 用户ID
     * @param conferenceId 大会ID
     * @param topicId 话题ID（可选）
     * @param liveId 直播ID
     * @param content 转发文案
     * @return 发布的转发帖子
     */
    Post liveShareCheckIn(Long userId, Long conferenceId, Long topicId, Long liveId, String content);
    
    /**
     * 检查用户今日是否已打卡（某类型）
     * @param userId 用户ID
     * @param checkInType 打卡类型（PHOTO=拍照, LIVE_SHARE=直播转发）
     * @return true=已打卡, false=未打卡
     */
    boolean hasTodayCheckedIn(Long userId, String checkInType);
}
