package com.quanxiaoha.airobot.reader;

import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;

import java.util.List;
import java.util.Map;

public interface FileDocumentReader {
    List<Document> load(Resource resource, Map<String, Object> metadatas);
}