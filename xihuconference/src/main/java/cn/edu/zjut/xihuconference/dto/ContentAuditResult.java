package cn.edu.zjut.xihuconference.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 内容审核结果DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentAuditResult {
    
    /**
     * 是否通过审核
     */
    private Boolean passed;
    
    /**
     * 审核失败原因
     */
    private String reason;
    
    /**
     * 检测到的违禁词列表
     */
    private List<String> detectedWords;
    
    /**
     * 审核成功的静态方法
     */
    public static ContentAuditResult success() {
        return new ContentAuditResult(true, null, null);
    }
    
    /**
     * 审核失败的静态方法
     */
    public static ContentAuditResult fail(String reason, List<String> detectedWords) {
        return new ContentAuditResult(false, reason, detectedWords);
    }
}
