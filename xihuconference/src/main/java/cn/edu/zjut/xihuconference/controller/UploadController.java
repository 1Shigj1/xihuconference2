package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import cn.edu.zjut.xihuconference.service.MinioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    private final MinioService minioService;

    /**
     * 上传图片
     */
    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            // 验证文件大小（最大5MB）
            if (file.getSize() > 5 * 1024 * 1024) {
                return Result.error("图片大小不能超过5MB");
            }

            // 上传到MinIO - 直播封面图片目录，保留原始文件名
            String url = minioService.uploadFile(file, MinioPathConfig.REPLAY_IMAGE_PATH, true);
            
            log.info("🖼️ 图片上传成功: fileName={}, size={}KB, url={}", 
                    file.getOriginalFilename(), file.getSize() / 1024, url);
            
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("fileName", file.getOriginalFilename());
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("❌ 图片上传失败", e);
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 上传视频
     */
    @PostMapping("/video")
    public Result<Map<String, String>> uploadVideo(@RequestParam("file") MultipartFile file) {
        try {
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("video/")) {
                return Result.error("只能上传视频文件");
            }

            // 验证文件大小（最大100MB）
            if (file.getSize() > 100 * 1024 * 1024) {
                return Result.error("视频大小不能超过100MB");
            }

            // 上传到MinIO - 通用视频目录，保留原始文件名
            String url = minioService.uploadFile(file, MinioPathConfig.NEWS_VIDEO_PATH, true);
            
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("fileName", file.getOriginalFilename());
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 上传文件（通用）
     */
    @PostMapping("/file")
    public Result<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            // 验证文件大小（最大50MB）
            if (file.getSize() > 50 * 1024 * 1024) {
                return Result.error("文件大小不能超过50MB");
            }

            // 上传到MinIO - 资料文件目录，保留原始文件名
            String url = minioService.uploadFile(file, MinioPathConfig.MATERIAL_PDF_PATH, true);
            
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("fileName", file.getOriginalFilename());
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 删除文件
     */
    @DeleteMapping
    public Result<Void> deleteFile(@RequestParam("fileName") String fileName) {
        try {
            minioService.deleteFile(fileName);
            return Result.success();
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }
}
