package com.quanxiaoha.airobot.reader;

import cn.hutool.core.collection.CollUtil;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class TxtReader implements FileDocumentReader {
    @Override
    public List<Document> load(Resource resource, Map<String, Object> metadatas) {
        TextReader textReader = new TextReader(resource);
        // 追加元数据
        if (CollUtil.isNotEmpty(metadatas)) {
            textReader.getCustomMetadata().putAll(metadatas);
        }
        return textReader.get();
    }
}