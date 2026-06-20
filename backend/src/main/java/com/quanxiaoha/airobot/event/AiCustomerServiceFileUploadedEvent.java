package com.quanxiaoha.airobot.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * @Author: 犬小哈
 * @Date: 2025/11/2 22:31
 * @Version: v1.0.0
 * @Description: AI 客服 Markdown 问答文件上传事件
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AiCustomerServiceFileUploadedEvent {

    /**
     * t_ai_customer_service_md_storage 表记录主键 ID
     */
    private Long id;

    /**
     * 存储路径
     */
    private String filePath;

    /**
     * 原始文件名
     */
    private String originalFileName;

    /**
     * 元数据
     */
    private Map<String, Object> metadatas;
}