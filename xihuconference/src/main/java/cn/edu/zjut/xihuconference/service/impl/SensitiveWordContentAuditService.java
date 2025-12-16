package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.dto.ContentAuditResult;
import cn.edu.zjut.xihuconference.service.ContentAuditService;
import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import com.github.houbb.sensitive.word.support.deny.WordDenys;
import com.github.houbb.sensitive.word.api.IWordDeny;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于开源库的内容审核Service实现
 * 使用 sensitive-word 库，自带常用违禁词库
 */
@Service
@Primary  // 设置为主实现，优先使用
public class SensitiveWordContentAuditService implements ContentAuditService {

    private SensitiveWordBs sensitiveWordBs;
    private List<String> customSensitiveWords = new ArrayList<>();

    /**
     * 初始化敏感词过滤器
     */
    @PostConstruct
    public void init() {
        System.out.println("===== 开始初始化 Sensitive-Word 敏感词库 =====");
        
        // 加载自定义词库
        final List<String> customWords = loadCustomWords();
        
        // 创建自定义词库提供者
        IWordDeny customWordDeny = new IWordDeny() {
            @Override
            public List<String> deny() {
                List<String> allWords = new ArrayList<>();
                // 添加默认词库
                allWords.addAll(WordDenys.defaults().deny());
                // 添加自定义词库
                if (!customWords.isEmpty()) {
                    allWords.addAll(customWords);
                }
                return allWords;
            }
        };
        
        // 初始化敏感词引擎
        sensitiveWordBs = SensitiveWordBs.newInstance()
                // 使用合并后的词库
                .wordDeny(customWordDeny)
                // 忽略大小写
                .ignoreCase(true)
                // 忽略宽度（全角半角）
                .ignoreWidth(true)
                // 忽略数字转换
                .ignoreNumStyle(true)
                // 忽略中文转换
                .ignoreChineseStyle(true)
                // 忽略英文转换
                .ignoreEnglishStyle(true)
                // 忽略重复词
                .ignoreRepeat(true)
                // 启用数字检测
                .enableNumCheck(true)
                // 启用邮箱检测
                .enableEmailCheck(true)
                // 启用网址检测
                .enableUrlCheck(true)
                // 初始化
                .init();
        
        if (!customWords.isEmpty()) {
            this.customSensitiveWords = customWords;
            System.out.println("已加载自定义敏感词: " + customWords.size() + " 个");
        }
        
        System.out.println("===== Sensitive-Word 敏感词库初始化完成 =====");
        System.out.println("===== 特性：自动过滤空格、符号、大小写、重复字符、数字替换等绕过手段 =====");
    }

    /**
     * 从配置文件加载自定义敏感词
     */
    private List<String> loadCustomWords() {
        List<String> words = new ArrayList<>();
        
        try {
            ClassPathResource resource = new ClassPathResource("sensitive-words.txt");
            if (!resource.exists()) {
                System.out.println("未找到 sensitive-words.txt，使用默认词库");
                return words;
            }
            
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    // 跳过空行和注释
                    if (!line.isEmpty() && !line.startsWith("#")) {
                        words.add(line);
                    }
                }
            }
            
            System.out.println("从 sensitive-words.txt 加载了 " + words.size() + " 个自定义敏感词");
        } catch (IOException e) {
            System.err.println("加载自定义敏感词文件失败: " + e.getMessage());
        }
        
        return words;
    }

    @Override
    public ContentAuditResult auditContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            return ContentAuditResult.success();
        }
        
        try {
            // 方案1：检测原始内容（依赖库的防绕过功能）
            List<String> detectedWords = sensitiveWordBs.findAll(content);
            if (detectedWords != null && !detectedWords.isEmpty()) {
                return buildFailResult(detectedWords);
            }
            
            // 方案2：预处理后再检测（手动防绕过增强）
            String processedContent = preprocessContent(content);
            if (!content.equals(processedContent)) {
                detectedWords = sensitiveWordBs.findAll(processedContent);
                if (detectedWords != null && !detectedWords.isEmpty()) {
                    return buildFailResult(detectedWords);
                }
            }
            
            return ContentAuditResult.success();
        } catch (Exception e) {
            System.err.println("敏感词检测异常: " + e.getMessage());
            e.printStackTrace();
            // 异常时默认通过，避免影响正常业务
            return ContentAuditResult.success();
        }
    }
    
    /**
     * 预处理内容：移除空格、特殊符号（增强防绕过）
     */
    private String preprocessContent(String content) {
        if (content == null) {
            return "";
        }
        
        // 移除所有空白字符（空格、制表符、换行等）
        String processed = content.replaceAll("\\s+", "");
        
        // 移除常见的绕过符号（英文符号）
        processed = processed.replaceAll("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?~`]", "");
        
        // 移除中文符号（使用 Unicode）
        processed = processed.replaceAll("[\u00B7\uFF01\uFFE5\u2026\uFF08\uFF09\u2014\u3010\u3011\u3001\uFF1B\uFF1A\u2018\u2019\u201C\u201D\uFF0C\u3002\u300A\u300B\uFF1F]", "");
        
        return processed;
    }
    
    /**
     * 构建失败结果
     */
    private ContentAuditResult buildFailResult(List<String> detectedWords) {
        if (detectedWords != null && !detectedWords.isEmpty()) {
            List<String> uniqueWords = detectedWords.stream()
                    .distinct()
                    .limit(5)
                    .toList();
            
            String words = String.join("、", uniqueWords);
            String reason = String.format("您的内容包含不当词汇【%s】，请修改后重新发布", words);
            return ContentAuditResult.fail(reason, uniqueWords);
        }
        return ContentAuditResult.success();
    }

    @Override
    public ContentAuditResult auditMultipleContent(String... contents) {
        if (contents == null || contents.length == 0) {
            return ContentAuditResult.success();
        }
        
        // 合并所有内容进行审核
        StringBuilder combinedContent = new StringBuilder();
        for (String content : contents) {
            if (content != null && !content.trim().isEmpty()) {
                combinedContent.append(content).append(" ");
            }
        }
        
        return auditContent(combinedContent.toString());
    }

    /**
     * 替换敏感词为***
     */
    public String replaceContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            return content;
        }
        return sensitiveWordBs.replace(content);
    }

    /**
     * 判断是否包含敏感词
     */
    public boolean containsSensitiveWord(String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }
        return sensitiveWordBs.contains(content);
    }

    /**
     * 动态添加敏感词
     */
    public void addSensitiveWords(List<String> words) {
        if (words == null || words.isEmpty()) {
            return;
        }
        
        customSensitiveWords.addAll(words);
        
        System.out.println("===== 已添加 " + words.size() + " 个自定义敏感词 =====");
    }
}
