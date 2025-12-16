package cn.edu.zjut.xihuconference;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("cn.edu.zjut.xihuconference.mapper")
@EnableScheduling
@EnableAsync  // 启用异步任务支持（用于录制文件上传）
public class XihuconferenceApplication {

    public static void main(String[] args) {
        SpringApplication.run(XihuconferenceApplication.class, args);
    }

}
