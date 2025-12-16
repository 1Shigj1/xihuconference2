package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.dto.ContentAuditResult;

/**
 * 内容审核Service接口
 */
public interface ContentAuditService {
    
    /**
     * 审核文本内容
     * @param content 待审核的内容
     * @return 审核结果
     */
    ContentAuditResult auditContent(String content);
    
    /**
     * 审核文本内容（支持多个字段）
     * @param contents 待审核的多个内容
     * @return 审核结果
     */
    ContentAuditResult auditMultipleContent(String... contents);
}
