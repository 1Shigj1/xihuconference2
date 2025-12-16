package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import cn.edu.zjut.xihuconference.dto.LiveStreamDTO;
import cn.edu.zjut.xihuconference.entity.LiveReplay;
import cn.edu.zjut.xihuconference.mapper.LiveReplayMapper;
import cn.edu.zjut.xihuconference.service.HLSUploadService;
import cn.edu.zjut.xihuconference.service.LiveConcurrentService;
import cn.edu.zjut.xihuconference.service.MinioService;
import cn.edu.zjut.xihuconference.service.SRSService;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * SRS 流媒体服务实现类
 */
@Service
@Slf4j
public class SRSServiceImpl implements SRSService {
    
    @Autowired
    private LiveReplayMapper liveReplayMapper;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Autowired
    private MinioClient minioClient;
    
    @Autowired
    private MinioPathConfig minioPathConfig;
    
    @Autowired
    private HLSUploadService hlsUploadService;
    
    @Autowired
    private LiveConcurrentService liveConcurrentService;
    
    @Value("${srs.server.host:localhost}")
    private String srsHost;
    
    @Value("${srs.server.rtmp-port:1935}")
    private Integer rtmpPort;
    
    @Value("${srs.server.http-port:8080}")
    private Integer httpPort;
    
    @Value("${srs.server.api-port:1985}")
    private Integer apiPort;
    
    private static final String STREAM_KEY_PREFIX = "live:stream:key:";
    private static final String STREAM_INFO_PREFIX = "live:stream:info:";
    private static final String LIVE_APP_NAME = "live";
    
    @Override
    public LiveStreamDTO createLiveStream(LiveStreamDTO request) {
        Long liveId = request.getLiveId();
        String title = request.getTitle();
        log.info("创建直播流: liveId={}, title={}", liveId, title);
        
        // 1. 生成推流密钥
        String streamKey = generateStreamKey(liveId);
        
        // 2. 存储推流密钥到 Redis（24小时有效）
        String redisKey = STREAM_KEY_PREFIX + liveId;
        redisTemplate.opsForValue().set(redisKey, streamKey, 24, TimeUnit.HOURS);
        
        // 3. 构建推流和播放地址
        String streamName = "stream_" + liveId;
        LiveStreamDTO dto = new LiveStreamDTO();
        dto.setLiveId(liveId);
        dto.setTitle(title);
        dto.setStreamKey(streamKey);
        dto.setRtmpPushUrl(String.format("rtmp://%s:%d/%s/%s?key=%s", 
            srsHost, rtmpPort, LIVE_APP_NAME, streamName, streamKey));
        dto.setRtmpPlayUrl(String.format("rtmp://%s:%d/%s/%s", 
            srsHost, rtmpPort, LIVE_APP_NAME, streamName));
        dto.setHlsPlayUrl(String.format("http://%s:%d/%s/%s.m3u8", 
            srsHost, httpPort, LIVE_APP_NAME, streamName));
        dto.setFlvPlayUrl(String.format("http://%s:%d/%s/%s.flv", 
            srsHost, httpPort, LIVE_APP_NAME, streamName));
        dto.setStatus(0);  // 未开始
        dto.setViewerCount(0);
        
        // 4. 缓存直播流信息
        String infoKey = STREAM_INFO_PREFIX + liveId;
        redisTemplate.opsForValue().set(infoKey, dto, 24, TimeUnit.HOURS);
        
        // 5. 更新数据库（使用 video_url 存储 HLS 播放地址）
        LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
        if (liveReplay != null) {
            liveReplay.setVideoUrl(dto.getHlsPlayUrl());
            liveReplay.setPushUrl(dto.getRtmpPushUrl());
            liveReplay.setStatus(0);  // 未开始
            liveReplayMapper.updateById(liveReplay);
        }
        
        log.info("直播流创建成功: {}", dto);
        return dto;
    }
    
    @Override
    public LiveStreamDTO getStreamInfo(Long liveId) {
        // 1. 尝试从缓存获取
        String infoKey = STREAM_INFO_PREFIX + liveId;
        LiveStreamDTO cached = (LiveStreamDTO) redisTemplate.opsForValue().get(infoKey);
        if (cached != null) {
            // 更新实时观看人数
            cached.setViewerCount(getViewerCount(liveId));
            return cached;
        }
        
        // 2. 从数据库重建信息
        LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
        if (liveReplay == null) {
            return null;
        }
        
        String streamName = "stream_" + liveId;
        LiveStreamDTO dto = new LiveStreamDTO();
        dto.setLiveId(liveId);
        dto.setTitle(liveReplay.getTitle());
        dto.setRtmpPlayUrl(String.format("rtmp://%s:%d/%s/%s", 
            srsHost, rtmpPort, LIVE_APP_NAME, streamName));
        dto.setHlsPlayUrl(String.format("http://%s:%d/%s/%s.m3u8", 
            srsHost, httpPort, LIVE_APP_NAME, streamName));
        dto.setFlvPlayUrl(String.format("http://%s:%d/%s/%s.flv", 
            srsHost, httpPort, LIVE_APP_NAME, streamName));
        dto.setStatus(liveReplay.getStatus());
        dto.setViewerCount(getViewerCount(liveId));
        
        return dto;
    }
    
    @Override
    public boolean startStream(Long liveId) {
        log.info("开始直播: liveId={}", liveId);
        
        // 1. 更新数据库状态
        LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
        if (liveReplay == null) {
            return false;
        }
        
        // 防止重复启动
        if (liveReplay.getStatus() == 1) {
            log.warn("直播已经在进行中,跳过重复启动: liveId={}", liveId);
            return true;
        }
        
        liveReplay.setStatus(1);  // 直播中
        liveReplay.setStartTime(LocalDateTime.now());
        liveReplayMapper.updateById(liveReplay);
        
        // 2. 更新缓存
        String infoKey = STREAM_INFO_PREFIX + liveId;
        LiveStreamDTO dto = (LiveStreamDTO) redisTemplate.opsForValue().get(infoKey);
        if (dto != null) {
            dto.setStatus(1);
            redisTemplate.opsForValue().set(infoKey, dto, 24, TimeUnit.HOURS);
        }
        
        // 3. 启动 HLS 切片实时上传监控
        String streamName = "stream_" + liveId;
        hlsUploadService.monitorAndUploadHLS(liveId, streamName);
        
        log.info("直播已开始，HLS 监控已启动: liveId={}", liveId);
        return true;
    }
    
    @Override
    public boolean stopStream(Long liveId) {
        log.info("结束直播: liveId={}", liveId);
        
        // 1. 同步Redis统计数据到数据库（包括更新status和endTime）
        try {
            liveConcurrentService.syncStatisticsOnLiveEnd(liveId);
            log.info("✅ 直播统计数据已同步到数据库: liveId={}", liveId);
        } catch (Exception e) {
            log.error("❌ 同步统计数据失败: liveId={}", liveId, e);
            // 失败时手动更新状态
            LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
            if (liveReplay != null) {
                liveReplay.setStatus(2);
                liveReplay.setEndTime(LocalDateTime.now());
                liveReplayMapper.updateById(liveReplay);
            }
        }
        
        // 2. 更新缓存
        String infoKey = STREAM_INFO_PREFIX + liveId;
        LiveStreamDTO dto = (LiveStreamDTO) redisTemplate.opsForValue().get(infoKey);
        if (dto != null) {
            dto.setStatus(2);
            redisTemplate.opsForValue().set(infoKey, dto, 24, TimeUnit.HOURS);
        }
        
        // 3. 断开推流（调用 SRS API）
        try {
            String streamName = "stream_" + liveId;
            String apiUrl = String.format("http://%s:%d/api/v1/clients?app=%s&stream=%s", 
                srsHost, apiPort, LIVE_APP_NAME, streamName);
            
            // 获取客户端列表并断开连接
            JSONObject response = restTemplate.getForObject(apiUrl, JSONObject.class);
            if (response != null && response.getInteger("code") == 0) {
                JSONArray clients = response.getJSONArray("clients");
                if (clients != null) {
                    for (int i = 0; i < clients.size(); i++) {
                        JSONObject client = clients.getJSONObject(i);
                        String clientId = client.getString("id");
                        
                        // 断开客户端
                        String kickUrl = String.format("http://%s:%d/api/v1/clients/%s", 
                            srsHost, apiPort, clientId);
                        restTemplate.delete(kickUrl);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("断开推流连接失败", e);
        }
        
        // 4. 异步上传 HLS 切片和录制文件到 MinIO
        String streamName = "stream_" + liveId;
        uploadHLSAndRecordingAsync(liveId, streamName);
        
        return true;
    }
    
    /**
     * 异步上传 HLS 切片和录制文件到 MinIO
     */
    @Async
    public void uploadHLSAndRecordingAsync(Long liveId, String streamName) {
        log.info("开始上传 HLS 和录制文件: liveId={}, stream={}", liveId, streamName);
        
        try {
            // 等待 SRS 完成所有文件写入和关闭
            // HLS 切片需要时间写入完成,录制文件也需要时间转封装
            // 增加等待时间确保所有切片都写入完成(特别是长时间直播)
            log.info("等待 30 秒,确保 SRS 完成所有文件写入...");
            Thread.sleep(30000);
            
            // 上传 HLS 切片到 MinIO
            hlsUploadService.uploadHLSToMinio(liveId, streamName, hlsUrl -> {
                if (hlsUrl != null) {
                    // 更新数据库为 HLS 地址
                    LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
                    if (liveReplay != null) {
                        liveReplay.setVideoUrl(hlsUrl);
                        liveReplayMapper.updateById(liveReplay);
                        log.info("HLS 地址已更新到数据库: liveId={}, url={}", liveId, hlsUrl);
                    }
                } else {
                    log.warn("HLS 上传失败,未更新 video_url: liveId={}", liveId);
                }
            });
            
            // 注意: DVR录制已禁用,仅使用HLS切片方式
            
        } catch (Exception e) {
            log.error("上传失败: liveId={}", liveId, e);
        }
    }
    
    /**
     * 异步上传录制文件到 MinIO（FLV格式作为备份）
     * 注意：这需要 SRS 配置了 DVR（录制）功能
     */
    @Async
    public void uploadRecordingToMinioAsync(Long liveId) {
        log.info("开始异步上传录制文件到 MinIO: liveId={}", liveId);
        
        try {
            // 等待 SRS 完成文件写入（10秒，给足够时间）
            Thread.sleep(10000);
            
            // SRS Docker 录制文件路径
            String streamName = "stream_" + liveId;
            
            // 录制目录（已通过 Docker 挂载到宿主机）
            String recordDir = String.format("./srs-records/%s", LIVE_APP_NAME);
            
            Path recordPath = Paths.get(recordDir);
            if (!Files.exists(recordPath)) {
                log.warn("录制目录不存在: {}, 尝试创建...", recordDir);
                Files.createDirectories(recordPath);
                log.warn("录制目录已创建，但录制文件可能还未生成");
                return;
            }
            
            log.info("查找录制文件: 目录={}, stream={}", recordDir, streamName);
            
            // 查找以 stream_X 开头的最新录制文件
            Optional<Path> latestFile = Files.list(recordPath)
                    .filter(path -> {
                        String filename = path.getFileName().toString();
                        return filename.startsWith(streamName + ".") && 
                               (filename.endsWith(".mp4") || filename.endsWith(".flv"));
                    })
                    .max(Comparator.comparingLong(path -> path.toFile().lastModified()));
            
            if (latestFile.isPresent()) {
                Path videoFile = latestFile.get();
                log.info("找到录制文件: {}, 大小: {} bytes", videoFile.getFileName(), videoFile.toFile().length());
                
                // 使用统一的路径配置
                String fileExtension = videoFile.toString().substring(videoFile.toString().lastIndexOf("."));
                String objectName = MinioPathConfig.REPLAY_VIDEO_PATH + "/live_" + liveId + "_" + 
                                    System.currentTimeMillis() + fileExtension;
                
                // 上传到 MinIO
                try (InputStream inputStream = new FileInputStream(videoFile.toFile())) {
                    minioClient.putObject(
                        PutObjectArgs.builder()
                            .bucket(minioPathConfig.getBucketName())
                            .object(objectName)
                            .stream(inputStream, videoFile.toFile().length(), -1)
                            .contentType(getContentType(fileExtension))
                            .build()
                    );
                    
                    log.info("录制文件已上传到 MinIO: bucket={}, object={}", 
                             minioPathConfig.getBucketName(), objectName);
                    
                    // 生成公网访问 URL
                    String videoUrl = minioPathConfig.buildPublicUrl(objectName);
                    
                    // 更新数据库
                    LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
                    if (liveReplay != null) {
                        liveReplay.setVideoUrl(videoUrl);
                        int updated = liveReplayMapper.updateById(liveReplay);
                        log.info("数据库更新结果: liveId={}, updated={}, url={}", liveId, updated, videoUrl);
                    } else {
                        log.warn("未找到直播记录: liveId={}", liveId);
                    }
                }
            } else {
                log.warn("未找到录制文件: liveId={}, 目录={}, 文件列表:", liveId, recordDir);
                // 列出目录中的所有文件（调试用）
                Files.list(recordPath).forEach(path -> 
                    log.warn("  - {}", path.getFileName())
                );
            }
            
        } catch (Exception e) {
            log.error("上传录制文件失败: liveId={}", liveId, e);
        }
    }
    
    /**
     * 根据文件扩展名获取 Content-Type
     */
    private String getContentType(String fileName) {
        if (fileName.endsWith(".mp4")) {
            return "video/mp4";
        } else if (fileName.endsWith(".flv")) {
            return "video/x-flv";
        } else if (fileName.endsWith(".m3u8")) {
            return "application/vnd.apple.mpegurl";
        }
        return "application/octet-stream";
    }
    
    @Override
    public List<LiveStreamDTO> getOnlineStreams() {
        try {
            // 调用 SRS API 获取所有流
            String apiUrl = String.format("http://%s:%d/api/v1/streams", srsHost, apiPort);
            JSONObject response = restTemplate.getForObject(apiUrl, JSONObject.class);
            
            List<LiveStreamDTO> result = new ArrayList<>();
            if (response != null && response.getInteger("code") == 0) {
                JSONArray streams = response.getJSONArray("streams");
                if (streams != null) {
                    for (int i = 0; i < streams.size(); i++) {
                        JSONObject stream = streams.getJSONObject(i);
                        String streamName = stream.getString("name");
                        
                        // 解析 liveId
                        if (streamName.startsWith("stream_")) {
                            Long liveId = Long.parseLong(streamName.substring(7));
                            LiveStreamDTO dto = getStreamInfo(liveId);
                            if (dto != null) {
                                result.add(dto);
                            }
                        }
                    }
                }
            }
            
            return result;
        } catch (Exception e) {
            log.error("获取在线直播列表失败", e);
            return Collections.emptyList();
        }
    }
    
    @Override
    public JSONObject getLiveStats(Long liveId) {
        try {
            String streamName = "stream_" + liveId;
            String apiUrl = String.format("http://%s:%d/api/v1/streams?app=%s&stream=%s", 
                srsHost, apiPort, LIVE_APP_NAME, streamName);
            
            JSONObject response = restTemplate.getForObject(apiUrl, JSONObject.class);
            if (response != null && response.getInteger("code") == 0) {
                return response.getJSONObject("stream");
            }
        } catch (Exception e) {
            log.error("获取直播统计失败: liveId={}", liveId, e);
        }
        
        return new JSONObject();
    }
    
    @Override
    public boolean validateStreamKey(Long liveId, String streamKey) {
        String redisKey = STREAM_KEY_PREFIX + liveId;
        String cachedKey = (String) redisTemplate.opsForValue().get(redisKey);
        return streamKey != null && streamKey.equals(cachedKey);
    }
    
    @Override
    public List<String> getRecordedFiles(Long liveId) {
        // 从 SRS 录制目录读取文件列表
        // 实际实现需要根据 SRS 的 DVR 配置路径
        // 这里返回模拟数据
        List<String> files = new ArrayList<>();
        files.add(String.format("/records/live/stream_%d.1234567890.flv", liveId));
        return files;
    }
    
    /**
     * 生成推流密钥
     */
    private String generateStreamKey(Long liveId) {
        return UUID.randomUUID().toString().replace("-", "") + "_" + liveId;
    }
    
    /**
     * 获取观看人数
     */
    private Integer getViewerCount(Long liveId) {
        try {
            String streamName = "stream_" + liveId;
            String apiUrl = String.format("http://%s:%d/api/v1/clients?app=%s&stream=%s", 
                srsHost, apiPort, LIVE_APP_NAME, streamName);
            
            JSONObject response = restTemplate.getForObject(apiUrl, JSONObject.class);
            if (response != null && response.getInteger("code") == 0) {
                JSONArray clients = response.getJSONArray("clients");
                return clients != null ? clients.size() : 0;
            }
        } catch (Exception e) {
            log.warn("获取观看人数失败: liveId={}", liveId);
        }
        
        return 0;
    }
    
    /**
     * 更新直播信息
     */
    @Override
    public boolean updateLive(Long liveId, LiveStreamDTO request) {
        try {
            LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
            if (liveReplay == null) {
                log.error("直播不存在: liveId={}", liveId);
                return false;
            }
            
            // 只允许更新以下字段
            if (request.getTitle() != null) {
                liveReplay.setTitle(request.getTitle());
            }
            if (request.getCoverImg() != null) {
                liveReplay.setCoverImg(request.getCoverImg());
            }
            if (request.getConferenceId() != null) {
                liveReplay.setConferenceId(request.getConferenceId());
            }
            if (request.getAgendaId() != null) {
                liveReplay.setAgendaId(request.getAgendaId());
            }
            
            int updated = liveReplayMapper.updateById(liveReplay);
            
            if (updated > 0) {
                log.info("更新直播信息成功: liveId={}, title={}", liveId, liveReplay.getTitle());
                return true;
            }
            
            return false;
        } catch (Exception e) {
            log.error("更新直播信息失败: liveId={}", liveId, e);
            return false;
        }
    }
    
    /**
     * 删除直播（管理员功能）
     */
    @Override
    public boolean deleteLive(Long liveId) {
        try {
            LiveReplay liveReplay = liveReplayMapper.selectById(liveId);
            if (liveReplay == null) {
                log.error("直播不存在: liveId={}", liveId);
                return false;
            }
            
            // 如果正在直播，不允许删除
            if (liveReplay.getStatus() == 1) {
                log.error("直播进行中，无法删除: liveId={}", liveId);
                return false;
            }
            
            // 删除数据库记录
            int deleted = liveReplayMapper.deleteById(liveId);
            
            if (deleted > 0) {
                // 清除 Redis 缓存
                String cacheKey = "live:stream:" + liveId;
                redisTemplate.delete(cacheKey);
                
                // TODO: 可选 - 删除 MinIO 中的视频文件和封面图片
                // 由于涉及文件管理，这里暂时只删除数据库记录
                // 如需删除文件，可以调用 minioService.deleteFile() 方法
                
                log.info("删除直播成功: liveId={}, title={}", liveId, liveReplay.getTitle());
                return true;
            }
            
            return false;
        } catch (Exception e) {
            log.error("删除直播失败: liveId={}", liveId, e);
            return false;
        }
    }
}
