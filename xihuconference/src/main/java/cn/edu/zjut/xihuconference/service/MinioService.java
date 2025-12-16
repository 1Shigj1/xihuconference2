package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.config.MinioPathConfig;
import io.minio.*;
import io.minio.errors.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioClient minioClient;
    
    @Autowired
    private MinioPathConfig minioPathConfig;

    /**
     * 上传文件到指定目录（使用UUID命名）
     * @param file 上传的文件
     * @param folder 目录路径（如 MinioPathConfig.REPLAY_IMAGE_PATH）
     * @return 文件的公网访问URL
     */
    public String uploadFile(MultipartFile file, String folder) throws Exception {
        return uploadFile(file, folder, false);
    }
    
    /**
     * 上传文件到指定目录
     * @param file 上传的文件
     * @param folder 目录路径（如 MinioPathConfig.REPLAY_IMAGE_PATH）
     * @param keepOriginalName 是否保留原始文件名（true=保留，false=使用UUID）
     * @return 文件的公网访问URL
     */
    public String uploadFile(MultipartFile file, String folder, boolean keepOriginalName) throws Exception {
        // 生成文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".") 
            ? originalFilename.substring(originalFilename.lastIndexOf(".")) 
            : "";
        
        String fileName;
        if (keepOriginalName && originalFilename != null) {
            // 保留原始文件名（去除特殊字符，避免路径问题）
            fileName = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        } else {
            // 使用UUID生成随机文件名
            fileName = UUID.randomUUID().toString() + extension;
        }
        
        String objectName = folder + "/" + fileName;

        // 上传文件到 MinIO
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(minioPathConfig.getBucketName())
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );

        log.info("文件上传成功: bucket={}, object={}, keepOriginalName={}", 
                 minioPathConfig.getBucketName(), objectName, keepOriginalName);
        
        // 返回公网访问URL（不使用预签名，直接返回永久URL）
        return minioPathConfig.buildPublicUrl(objectName);
    }

    /**
     * 获取文件访问URL（预签名，7天有效期）
     * 注意：一般不需要使用此方法，直接使用 buildPublicUrl 即可
     */
    public String getFileUrl(String objectName) throws Exception {
        return minioClient.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket(minioPathConfig.getBucketName())
                .object(objectName)
                .expiry(7, TimeUnit.DAYS)
                .build()
        );
    }

    /**
     * 删除文件
     * @param objectName 对象名称或完整URL
     */
    public void deleteFile(String objectName) throws Exception {
        // 如果传入的是完整URL，提取对象名称
        String actualObjectName = minioPathConfig.extractObjectName(objectName);
        
        minioClient.removeObject(
            RemoveObjectArgs.builder()
                .bucket(minioPathConfig.getBucketName())
                .object(actualObjectName)
                .build()
        );
        
        log.info("文件删除成功: object={}", actualObjectName);
    }

    /**
     * 检查文件是否存在
     * @param objectName 对象名称或完整URL
     */
    public boolean fileExists(String objectName) {
        try {
            String actualObjectName = minioPathConfig.extractObjectName(objectName);
            
            minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(minioPathConfig.getBucketName())
                    .object(actualObjectName)
                    .build()
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
