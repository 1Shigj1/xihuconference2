package cn.edu.zjut.xihuconference.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * MinIO 初始化配置
 * 应用启动时自动创建 bucket 并设置公开访问权限
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MinioInitializer implements ApplicationRunner {

    private final MinioClient minioClient;
    private final MinioPathConfig minioPathConfig;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String bucketName = minioPathConfig.getBucketName();
        
        try {
            // 检查 bucket 是否存在
            boolean bucketExists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(bucketName)
                    .build()
            );

            if (!bucketExists) {
                // 创建 bucket
                minioClient.makeBucket(
                    MakeBucketArgs.builder()
                        .bucket(bucketName)
                        .build()
                );
                log.info("MinIO bucket 创建成功: {}", bucketName);

                // 设置 bucket 为公开读取（允许匿名访问）
                String policy = String.format("""
                    {
                      "Version": "2012-10-17",
                      "Statement": [
                        {
                          "Effect": "Allow",
                          "Principal": {"AWS": "*"},
                          "Action": ["s3:GetObject"],
                          "Resource": ["arn:aws:s3:::%s/*"]
                        }
                      ]
                    }
                    """, bucketName);

                minioClient.setBucketPolicy(
                    SetBucketPolicyArgs.builder()
                        .bucket(bucketName)
                        .config(policy)
                        .build()
                );
                log.info("MinIO bucket 权限设置成功: {} (公开读取)", bucketName);
            } else {
                log.info("MinIO bucket 已存在: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("MinIO 初始化失败: {}", e.getMessage(), e);
            throw e;
        }
    }
}
