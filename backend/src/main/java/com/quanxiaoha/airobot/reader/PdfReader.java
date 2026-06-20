package com.quanxiaoha.airobot.reader;

import cn.hutool.core.collection.CollUtil;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class PdfReader implements FileDocumentReader {
    @Override
    public List<Document> load(Resource resource, Map<String, Object> metadatas) {
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(resource);
        List<Document> docList = pdfReader.get();
        // 批量绑定元数据
        if (CollUtil.isNotEmpty(metadatas)) {
            for (Document doc : docList) {
                doc.getMetadata().putAll(metadatas);
            }
        }
        return docList;
    }
}