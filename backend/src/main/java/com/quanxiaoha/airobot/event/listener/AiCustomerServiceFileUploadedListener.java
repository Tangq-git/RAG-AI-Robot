package com.quanxiaoha.airobot.event.listener;

import com.quanxiaoha.airobot.domain.dos.AiCustomerServiceFileStorageDO;
import com.quanxiaoha.airobot.domain.mapper.AiCustomerServiceFileStorageMapper;
import com.quanxiaoha.airobot.enums.AiCustomerServiceFileStatusEnum;
import com.quanxiaoha.airobot.event.AiCustomerServiceFileUploadedEvent;
import com.quanxiaoha.airobot.reader.FileReaderFactory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.FileSystemResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class AiCustomerServiceFileUploadedListener {

    // 替换：注入工厂，不再单独注入MarkdownReader
    @Resource
    private FileReaderFactory fileReaderFactory;
    @Resource
    private VectorStore vectorStore;
    @Resource
    private AiCustomerServiceFileStorageMapper aiCustomerServiceFileStorageMapper;
    @Resource
    private TransactionTemplate transactionTemplate;

    /**
     * 多格式文件向量化处理：md/txt/pdf
     */
    @EventListener
    @Async("eventTaskExecutor")
    public void vectorizing(AiCustomerServiceFileUploadedEvent event) {
        log.info("## 文件上传事件触发：{}", event);
        Long fileId = event.getId();
        String filePath = event.getFilePath();
        String originalFileName = event.getOriginalFileName();
        Map<String, Object> metadatas = event.getMetadatas();

        // 更新状态：向量化中
        aiCustomerServiceFileStorageMapper.updateById(AiCustomerServiceFileStorageDO.builder()
                .id(fileId)
                .status(AiCustomerServiceFileStatusEnum.VECTORIZING.getCode())
                .updateTime(LocalDateTime.now())
                .build());

        // 编程式事务
        Boolean isSuccess = transactionTemplate.execute(status -> {
            try {
                // 包装本地文件资源
                org.springframework.core.io.Resource resource = new FileSystemResource(filePath);
                // 【核心改动】工厂自动根据文件名后缀匹配对应阅读器
                List<Document> documents = fileReaderFactory.readFile(originalFileName, resource, metadatas);
                log.info("## 文件{}解析完成，生成文档数量：{}", originalFileName, documents.size());

                // 循环写入向量库，重复文档跳过
                for (Document document : documents) {
                    List<Document> similarDocs = vectorStore.similaritySearch(SearchRequest.builder()
                            .query(document.getText())
                            .topK(1)
                            .build());
                    if (!similarDocs.isEmpty() && similarDocs.get(0).getScore() > 0.99) {
                        continue;
                    }
                    vectorStore.add(List.of(document));
                }

                // 更新状态：处理完成
                aiCustomerServiceFileStorageMapper.updateById(AiCustomerServiceFileStorageDO.builder()
                        .id(fileId)
                        .status(AiCustomerServiceFileStatusEnum.COMPLETED.getCode())
                        .updateTime(LocalDateTime.now())
                        .build());
                return true;
            } catch (Exception ex) {
                log.error("## 文件{}向量化失败: {}", originalFileName, event, ex);
                status.setRollbackOnly();
                return false;
            }
        });

        // 处理失败，更新状态为失败
        if (!isSuccess) {
            aiCustomerServiceFileStorageMapper.updateById(AiCustomerServiceFileStorageDO.builder()
                    .id(fileId)
                    .status(AiCustomerServiceFileStatusEnum.FAILED.getCode())
                    .updateTime(LocalDateTime.now())
                    .build());
        }
    }
}