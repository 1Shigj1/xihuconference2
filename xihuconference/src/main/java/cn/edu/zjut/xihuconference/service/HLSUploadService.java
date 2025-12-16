package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.ListObjectsArgs;
import io.minio.Result;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

/**
 * HLS 切片上传服务
 * 负责将 SRS 生成的 HLS 切片（.m3u8 和 .ts 文件）上传到 MinIO
 */
@Slf4j
@Service
public class HLSUploadService {

    @Autowired
    private MinioClient minioClient;
    
    @Autowired
    private MinioPathConfig minioPathConfig;
    
    // 记录每个直播ID已上传的ts切片文件名（用于生成完整m3u8）
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<String>> uploadedTsFiles = new ConcurrentHashMap<>();

    /**
     * 异步上传 HLS 切片到 MinIO
     * @param liveId 直播ID
     * @param streamName 流名称（如 stream_8）
     * @param callback 上传完成后的回调,传递 MinIO URL
     */
    @Async
    public void uploadHLSToMinio(Long liveId, String streamName, java.util.function.Consumer<String> callback) {
        log.info("开始上传 HLS 切片到 MinIO: liveId={}, stream={}", liveId, streamName);
        
        try {
            // 不需要额外等待,因为调用方已经等待了30秒
            // TimeUnit.SECONDS.sleep(5);
            
            // SRS HLS 输出目录(Docker容器挂载到宿主机的路径)
            String hlsDir = "./srs-hls";
            Path hlsPath = Paths.get(hlsDir);
            
            if (!Files.exists(hlsPath)) {
                log.error("HLS 目录不存在: {}，请检查 SRS 配置和 Docker 挂载", hlsDir);
                log.error("当前工作目录: {}", System.getProperty("user.dir"));
                if (callback != null) {
                    callback.accept(null);
                }
                return;
            }
            
            log.info("HLS 目录路径: {}, 绝对路径: {}", hlsDir, hlsPath.toAbsolutePath());
            
            // 列出目录中所有文件,用于调试
            try (DirectoryStream<Path> allFiles = Files.newDirectoryStream(hlsPath)) {
                List<String> fileList = new ArrayList<>();
                for (Path file : allFiles) {
                    fileList.add(file.getFileName().toString());
                }
                log.info("HLS 目录中共有 {} 个文件: {}", fileList.size(), 
                    fileList.size() <= 10 ? fileList : fileList.subList(0, 10) + "...");
            }
            
            // MinIO 存储路径前缀
            String minioPrefix = MinioPathConfig.REPLAY_VIDEO_PATH + "/live_" + liveId;
            
            List<String> tsFileNames = new ArrayList<>();
            
            // 1. 优先从备份目录批量上传（监控时已备份的所有文件）
            Path backupDir = Paths.get("./srs-hls-backup/live_" + liveId);
            if (Files.exists(backupDir)) {
                log.info("从备份目录批量上传ts切片: {}", backupDir.toAbsolutePath());
                
                List<Path> backupFiles = new ArrayList<>();
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(backupDir, "*.ts")) {
                    for (Path backupFile : stream) {
                        backupFiles.add(backupFile);
                    }
                }
                
                // 按序号排序（提取文件名中的数字）
                backupFiles.sort((p1, p2) -> {
                    String name1 = p1.getFileName().toString();
                    String name2 = p2.getFileName().toString();
                    
                    // 提取序号：stream_31-123.ts -> 123
                    try {
                        int seq1 = extractSequenceNumber(name1);
                        int seq2 = extractSequenceNumber(name2);
                        return Integer.compare(seq1, seq2);
                    } catch (Exception e) {
                        // 如果提取失败，按字符串排序
                        return name1.compareTo(name2);
                    }
                });
                log.info("备份目录中找到 {} 个ts文件，开始批量上传", backupFiles.size());
                
                // 批量上传所有备份的ts文件
                int uploadCount = 0;
                for (Path backupFile : backupFiles) {
                    String fileName = backupFile.getFileName().toString();
                    String objectName = minioPrefix + "/" + fileName;
                    
                    try {
                        uploadFileToMinio(backupFile.toFile(), objectName, "video/mp2t");
                        tsFileNames.add(fileName);
                        uploadCount++;
                        
                        if (uploadCount % 10 == 0) {
                            log.info("批量上传进度: {}/{}", uploadCount, backupFiles.size());
                        }
                    } catch (Exception e) {
                        log.error("上传备份ts文件失败: {}", fileName, e);
                    }
                }
                
                log.info("批量上传完成: 成功 {}/{} 个文件", uploadCount, backupFiles.size());
                
            } else {
                // 2. 如果备份目录不存在，使用记录的ts切片列表从MinIO获取
                CopyOnWriteArrayList<String> recordedTsFiles = uploadedTsFiles.get(liveId);
                if (recordedTsFiles != null && !recordedTsFiles.isEmpty()) {
                    tsFileNames.addAll(recordedTsFiles);
                    log.info("使用记录的ts切片列表: {} 个文件", tsFileNames.size());
                } else {
                    // 3. 尝试从MinIO列出已上传的ts文件
                    log.warn("未找到备份目录和记录，尝试从MinIO获取: liveId={}", liveId);
                    try {
                        Iterable<Result<Item>> results = minioClient.listObjects(
                            ListObjectsArgs.builder()
                                .bucket(minioPathConfig.getBucketName())
                                .prefix(minioPrefix + "/")
                                .build()
                        );
                        
                        for (Result<Item> result : results) {
                            Item item = result.get();
                            String objectName = item.objectName();
                            if (objectName.endsWith(".ts")) {
                                String fileName = objectName.substring(objectName.lastIndexOf('/') + 1);
                                tsFileNames.add(fileName);
                            }
                        }
                        
                        if (!tsFileNames.isEmpty()) {
                            // 按序号排序
                            tsFileNames.sort((name1, name2) -> {
                                try {
                                    int seq1 = extractSequenceNumber(name1);
                                    int seq2 = extractSequenceNumber(name2);
                                    return Integer.compare(seq1, seq2);
                                } catch (Exception e) {
                                    return name1.compareTo(name2);
                                }
                            });
                            log.info("从MinIO获取到 {} 个ts切片", tsFileNames.size());
                        }
                    } catch (Exception e) {
                        log.error("从MinIO列出ts文件失败", e);
                    }
                    
                    // 4. 最后从srs-hls目录扫描并上传
                    if (tsFileNames.isEmpty()) {
                        log.warn("所有方式都失败，从srs-hls目录扫描: liveId={}", liveId);
                        List<Path> tsFiles = new ArrayList<>();
                        try (DirectoryStream<Path> stream = Files.newDirectoryStream(hlsPath, streamName + "-*.ts")) {
                            for (Path tsFile : stream) {
                                tsFiles.add(tsFile);
                            }
                        }
                        
                        tsFiles.sort(Comparator.comparing(p -> p.getFileName().toString()));
                        log.info("找到 {} 个本地TS切片文件待上传", tsFiles.size());
                        
                        for (Path tsFile : tsFiles) {
                            String fileName = tsFile.getFileName().toString();
                            String objectName = minioPrefix + "/" + fileName;
                            
                            uploadFileToMinio(tsFile.toFile(), objectName, "video/mp2t");
                            tsFileNames.add(fileName);
                        }
                    }
                }
            }
            
            log.info("最终收集到 {} 个 TS 切片文件", tsFileNames.size());
            
            // 2. 重新生成包含所有切片的完整 m3u8 文件
            Path m3u8File = hlsPath.resolve(streamName + ".m3u8");
            if (Files.exists(m3u8File)) {
                // 读取原始 m3u8 获取切片时长信息
                String originalM3u8 = new String(Files.readAllBytes(m3u8File));
                
                // 重新生成完整的 m3u8,包含所有上传的切片
                StringBuilder newM3u8 = new StringBuilder();
                newM3u8.append("#EXTM3U\n");
                newM3u8.append("#EXT-X-VERSION:3\n");
                newM3u8.append("#EXT-X-TARGETDURATION:4\n"); // 3秒切片,向上取整为4
                newM3u8.append("#EXT-X-MEDIA-SEQUENCE:0\n");
                
                // 添加所有切片(按顺序)
                for (String tsFileName : tsFileNames) {
                    newM3u8.append("#EXTINF:3.000,\n"); // 每个切片3秒
                    newM3u8.append(tsFileName).append("\n");
                }
                
                // 添加结束标记
                newM3u8.append("#EXT-X-ENDLIST\n");
                
                String m3u8Content = newM3u8.toString();
                int segmentCount = tsFileNames.size();
                
                log.info("重新生成 M3U8: 包含 {} 个切片,预计时长 {} 秒", 
                    segmentCount, segmentCount * 3);
                log.info("M3U8内容预览（前200字符）: {}", 
                    m3u8Content.length() > 200 ? m3u8Content.substring(0, 200) : m3u8Content);
                
                // 上传新生成的 m3u8 文件
                String m3u8ObjectName = minioPrefix + "/" + streamName + ".m3u8";
                uploadStringToMinio(m3u8Content, m3u8ObjectName, "application/vnd.apple.mpegurl");
                
                String m3u8Url = minioPathConfig.buildPublicUrl(m3u8ObjectName);
                log.info("HLS 上传完成: m3u8={}, ts切片总数={}", m3u8Url, segmentCount);
                
                // 清理记录
                uploadedTsFiles.remove(liveId);
                log.info("已清理liveId={} 的ts切片记录", liveId);
                
                // 清理备份目录（可选，释放磁盘空间）
                try {
                    Path backupDirToDelete = Paths.get("./srs-hls-backup/live_" + liveId);
                    if (Files.exists(backupDirToDelete)) {
                        Files.walk(backupDirToDelete)
                            .sorted(Comparator.reverseOrder())
                            .forEach(path -> {
                                try {
                                    Files.delete(path);
                                } catch (IOException e) {
                                    log.warn("删除备份文件失败: {}", path, e);
                                }
                            });
                        log.info("已清理备份目录: {}", backupDirToDelete);
                    }
                } catch (Exception e) {
                    log.warn("清理备份目录失败", e);
                }
                
                // 通过回调返回URL
                if (callback != null) {
                    callback.accept(m3u8Url);
                }
            } else {
                log.warn("未找到 m3u8 文件: {}", m3u8File);
                if (callback != null) {
                    callback.accept(null);
                }
            }
            
        } catch (Exception e) {
            log.error("上传 HLS 切片失败: liveId={}", liveId, e);
            if (callback != null) {
                callback.accept(null);
            }
        }
    }

    /**
     * 监控直播，定期上传 HLS 切片
     * @param liveId 直播ID
     * @param streamName 流名称
     */
    @Async
    public void monitorAndUploadHLS(Long liveId, String streamName) {
        log.info("开始监控并上传 HLS 切片: liveId={}, stream={}", liveId, streamName);
        
        // 初始化该直播的ts文件列表
        uploadedTsFiles.putIfAbsent(liveId, new CopyOnWriteArrayList<>());
        CopyOnWriteArrayList<String> tsFileList = uploadedTsFiles.get(liveId);
        
        try {
            // SRS输出到 srs-hls/ 根目录（通过Docker挂载）
            String hlsDir = "./srs-hls";
            Path hlsPath = Paths.get(hlsDir);
            
            if (!Files.exists(hlsPath)) {
                log.error("HLS 目录不存在: {}，请检查 SRS 配置和 Docker 挂载", hlsDir);
                log.error("当前工作目录: {}", System.getProperty("user.dir"));
                // 尝试创建目录
                try {
                    Files.createDirectories(hlsPath);
                    log.info("HLS 目录已创建: {}", hlsPath.toAbsolutePath());
                } catch (IOException e) {
                    log.error("创建 HLS 目录失败", e);
                    return;
                }
            }
            
            log.info("开始监控 HLS 目录: {}, 绝对路径: {}", hlsDir, hlsPath.toAbsolutePath());
            
            // MinIO 存储路径前缀
            String minioPrefix = MinioPathConfig.REPLAY_VIDEO_PATH + "/live_" + liveId;
            
            // 先扫描已存在的ts文件（防止监控启动前已经生成的切片）
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(hlsPath, streamName + "-*.ts")) {
                int initialCount = 0;
                for (Path existingTs : stream) {
                    String fileName = existingTs.getFileName().toString();
                    // 备份已存在的文件
                    Path backupDir = Paths.get("./srs-hls-backup/live_" + liveId);
                    Files.createDirectories(backupDir);
                    Path backupFile = backupDir.resolve(fileName);
                    
                    try {
                        Files.copy(existingTs, backupFile, StandardCopyOption.REPLACE_EXISTING);
                        if (!tsFileList.contains(fileName)) {
                            tsFileList.add(fileName);
                            initialCount++;
                        }
                    } catch (Exception e) {
                        log.warn("备份已存在的ts文件失败: {}", fileName, e);
                    }
                }
                if (initialCount > 0) {
                    log.info("备份了 {} 个已存在的ts文件", initialCount);
                }
            } catch (Exception e) {
                log.warn("扫描已存在ts文件失败", e);
            }
            
            // 使用 WatchService 监控文件变化
            try (WatchService watchService = FileSystems.getDefault().newWatchService()) {
                hlsPath.register(watchService, 
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY);
                
                log.info("开始监控 HLS 目录: {}", hlsDir);
                
                // 监控 60 分钟
                long endTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(60);
                int noEventCount = 0;
                long lastScanTime = System.currentTimeMillis();
                
                while (System.currentTimeMillis() < endTime) {
                    WatchKey key = watchService.poll(5, TimeUnit.SECONDS);
                    if (key == null) {
                        noEventCount++;
                        
                        // 每10秒扫描一次目录，备份所有ts文件（防止SRS删除）
                        long now = System.currentTimeMillis();
                        if (now - lastScanTime > 10000) {
                            scanAndBackupAllTs(hlsPath, streamName, liveId, tsFileList);
                            lastScanTime = now;
                        }
                        
                        // 每30秒输出一次状态
                        if (noEventCount % 6 == 0) {
                            log.info("监控中... 已备份 {} 个ts文件", tsFileList.size());
                        }
                        continue;
                    }
                    
                    for (WatchEvent<?> event : key.pollEvents()) {
                        Path changedFile = (Path) event.context();
                        String fileName = changedFile.toString();
                        
                        // 只处理当前流的 TS 和 M3U8 文件
                        if (fileName.startsWith(streamName)) {
                            Path fullPath = hlsPath.resolve(changedFile);
                            
                            if (fileName.endsWith(".ts")) {
                                // 等待文件写入完成
                                TimeUnit.MILLISECONDS.sleep(500);
                                waitForFileStable(fullPath.toFile());
                                
                                // 立即备份文件到本地（快速操作，防止SRS删除）
                                Path backupDir = Paths.get("./srs-hls-backup/live_" + liveId);
                                Files.createDirectories(backupDir);
                                Path backupFile = backupDir.resolve(fileName);
                                
                                try {
                                    // 只复制到备份目录，不立即上传MinIO（减轻实时负担）
                                    Files.copy(fullPath, backupFile, StandardCopyOption.REPLACE_EXISTING);
                                    
                                    // 记录已备份的ts文件
                                    if (!tsFileList.contains(fileName)) {
                                        tsFileList.add(fileName);
                                        log.debug("备份 TS 切片: {} (总计: {})", fileName, tsFileList.size());
                                    }
                                } catch (Exception e) {
                                    log.error("备份 TS 切片失败: {}", fileName, e);
                                }
                                
                            } else if (fileName.endsWith(".m3u8")) {
                                // 等待文件写入完成
                                TimeUnit.SECONDS.sleep(1);
                                
                                // 读取并修改 m3u8 内容
                                String m3u8Content = new String(Files.readAllBytes(fullPath));
                                
                                // 替换 TS 文件路径为相对路径（保持原有格式）
                                // 不做替换，保持原始路径，因为 TS 文件也在同一目录
                                
                                String objectName = minioPrefix + "/" + fileName;
                                uploadStringToMinio(m3u8Content, objectName, "application/vnd.apple.mpegurl");
                                log.debug("实时更新 M3U8: {}", fileName);
                            }
                        }
                    }
                    
                    key.reset();
                }
                
                // 对ts文件列表按序号排序
                tsFileList.sort((name1, name2) -> {
                    try {
                        int seq1 = extractSequenceNumber(name1);
                        int seq2 = extractSequenceNumber(name2);
                        return Integer.compare(seq1, seq2);
                    } catch (Exception e) {
                        return name1.compareTo(name2);
                    }
                });
                log.info("HLS 监控结束: liveId={}, 共记录 {} 个ts切片", liveId, tsFileList.size());
                
            } catch (IOException e) {
                log.error("监控 HLS 目录失败", e);
            }
            
        } catch (Exception e) {
            log.error("监控上传 HLS 失败: liveId={}", liveId, e);
        }
    }

    /**
     * 上传文件到 MinIO (带重试机制,处理文件被占用情况)
     */
    private void uploadFileToMinio(File file, String objectName, String contentType) throws Exception {
        int maxRetries = 3;
        int retryDelayMs = 500;
        
        for (int i = 0; i < maxRetries; i++) {
            try (InputStream inputStream = new FileInputStream(file)) {
                minioClient.putObject(
                    PutObjectArgs.builder()
                        .bucket(minioPathConfig.getBucketName())
                        .object(objectName)
                        .stream(inputStream, file.length(), -1)
                        .contentType(contentType)
                        .build()
                );
                return; // 上传成功,返回
            } catch (FileNotFoundException e) {
                if (i < maxRetries - 1) {
                    log.warn("文件被占用,等待重试 ({}/{}): {}", i + 1, maxRetries, file.getName());
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new Exception("上传被中断", ie);
                    }
                } else {
                    log.error("文件上传失败,已重试 {} 次: {}", maxRetries, file.getName());
                    throw e;
                }
            }
        }
    }

    /**
     * 等待文件写入稳定(大小不再变化)
     */
    private void waitForFileStable(File file) {
        long lastSize = -1;
        int maxWait = 10; // 最多等待10次
        int waitCount = 0;
        
        try {
            while (waitCount < maxWait) {
                long currentSize = file.length();
                if (currentSize == lastSize && currentSize > 0) {
                    return; // 文件大小稳定
                }
                lastSize = currentSize;
                Thread.sleep(100);
                waitCount++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 上传字符串内容到 MinIO
     */
    private void uploadStringToMinio(String content, String objectName, String contentType) throws Exception {
        byte[] bytes = content.getBytes();
        try (InputStream inputStream = new java.io.ByteArrayInputStream(bytes)) {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(minioPathConfig.getBucketName())
                    .object(objectName)
                    .stream(inputStream, bytes.length, -1)
                    .contentType(contentType)
                    .build()
            );
        }
    }
    
    /**
     * 从ts文件名中提取序号
     * 例如: stream_31-123.ts -> 123
     */
    private int extractSequenceNumber(String fileName) {
        // 找到最后一个 '-' 和 '.ts' 之间的数字
        int dashIndex = fileName.lastIndexOf('-');
        int dotIndex = fileName.lastIndexOf('.');
        
        if (dashIndex > 0 && dotIndex > dashIndex) {
            String seqStr = fileName.substring(dashIndex + 1, dotIndex);
            return Integer.parseInt(seqStr);
        }
        
        return 0;
    }
    
    /**
     * 扫描并备份所有ts文件（防止SRS自动清理导致文件丢失）
     */
    private void scanAndBackupAllTs(Path hlsPath, String streamName, Long liveId, CopyOnWriteArrayList<String> tsFileList) {
        try {
            Path backupDir = Paths.get("./srs-hls-backup/live_" + liveId);
            Files.createDirectories(backupDir);
            
            int newBackupCount = 0;
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(hlsPath, streamName + "-*.ts")) {
                for (Path tsFile : stream) {
                    String fileName = tsFile.getFileName().toString();
                    
                    // 跳过临时文件
                    if (fileName.endsWith(".tmp")) {
                        continue;
                    }
                    
                    Path backupFile = backupDir.resolve(fileName);
                    
                    // 如果备份文件不存在，则备份
                    if (!Files.exists(backupFile)) {
                        try {
                            Files.copy(tsFile, backupFile, StandardCopyOption.REPLACE_EXISTING);
                            if (!tsFileList.contains(fileName)) {
                                tsFileList.add(fileName);
                                newBackupCount++;
                            }
                        } catch (Exception e) {
                            log.warn("备份ts文件失败: {}", fileName, e);
                        }
                    }
                }
            }
            
            if (newBackupCount > 0) {
                log.info("定时扫描: 新备份 {} 个ts文件，总计 {} 个", newBackupCount, tsFileList.size());
            }
        } catch (Exception e) {
            log.error("扫描备份ts文件失败", e);
        }
    }
}
