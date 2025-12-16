package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.InteractionLog;
import cn.edu.zjut.xihuconference.entity.LiveQuestion;
import cn.edu.zjut.xihuconference.entity.LiveSignature;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.LiveQuestionMapper;
import cn.edu.zjut.xihuconference.mapper.LiveSignatureMapper;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/live")
@CrossOrigin
public class LiveInteractionController {

    @Autowired
    private LiveQuestionMapper liveQuestionMapper;

    @Autowired
    private LiveSignatureMapper liveSignatureMapper;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;  // 添加WebSocket消息模板

    // --- Questions ---

    @GetMapping("/{id}/questions")
    public Result<List<LiveQuestion>> getQuestions(@PathVariable Long id) {
        List<LiveQuestion> list = liveQuestionMapper.selectByActivityId(id);
        return Result.success(list);
    }

    @PostMapping("/questions")
    public Result<String> addQuestion(@RequestBody LiveQuestion question) {
        if (question.getUserId() == null || question.getLiveId() == null) {
            return Result.error("参数不完整");
        }
        question.setStatus(0);
        liveQuestionMapper.insert(question);
        
        // 通过WebSocket广播新提问
        messagingTemplate.convertAndSend(
            "/topic/live/" + question.getLiveId() + "/question", 
            question
        );
        
        return Result.success("提问成功");
    }

    @Data
    public static class AnswerRequest {
        private Long id;
        private String content;
    }

    @PostMapping("/questions/answer")
    public Result<String> answerQuestion(@RequestBody AnswerRequest request) {
        log.info("Received answer request: {}", request);
        
        if (request.getId() == null || request.getContent() == null || request.getContent().trim().isEmpty()) {
            return Result.error("参数不完整");
        }
        
        try {
            LiveQuestion question = liveQuestionMapper.selectById(request.getId());
            if (question == null) {
                return Result.error("问题不存在");
            }
            
            question.setAnswerContent(request.getContent());
            question.setStatus(1); // Set status to answered
            liveQuestionMapper.updateById(question);
            
            // 通过WebSocket广播回答更新
            messagingTemplate.convertAndSend(
                "/topic/live/" + question.getLiveId() + "/answer", 
                question
            );
            
            log.info("Question {} answered successfully", request.getId());
            return Result.success("回答成功");
        } catch (Exception e) {
            log.error("Error answering question: ", e);
            return Result.error("系统异常: " + e.getMessage());
        }
    }

    // --- Signatures ---

    @GetMapping("/{id}/signatures")
    public Result<List<LiveSignature>> getSignatures(@PathVariable Long id) {
        log.info("📋 获取签名列表，liveId: {}", id);
        List<LiveSignature> list = liveSignatureMapper.selectByActivityId(id);
        log.info("✅ 查询到 {} 条签名记录", list.size());
        if (!list.isEmpty()) {
            log.info("🖼️ 第一条签名内容示例: {}", list.get(0).getContent());
        }
        return Result.success(list);
    }

    @PostMapping("/signatures")
    public Result<String> addSignature(@RequestBody LiveSignature signature) {
        log.info("📝 收到签名提交请求: userId={}, liveId={}, content={}", 
                signature.getUserId(), signature.getLiveId(), signature.getContent());
        
        if (signature.getUserId() == null || signature.getLiveId() == null) {
            log.warn("⚠️ 参数不完整: userId={}, liveId={}", signature.getUserId(), signature.getLiveId());
            return Result.error("参数不完整");
        }
        
        // 检查content是否为图片URL
        if (signature.getContent() != null && signature.getContent().startsWith("http")) {
            log.info("✅ 签名内容为图片URL: {}", signature.getContent());
        } else {
            log.info("📄 签名内容为文本: {}", signature.getContent());
        }
        
        liveSignatureMapper.insert(signature);
        log.info("💾 签名已保存到数据库，ID: {}", signature.getId());
        
        // 通过WebSocket广播新签名
        messagingTemplate.convertAndSend(
            "/topic/live/" + signature.getLiveId() + "/signature", 
            signature
        );
        
        return Result.success("签名成功");
    }
}

