package com.quanxiaoha.airobot.reader;

import jakarta.annotation.Resource;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component // 新增：交给Spring容器管理
public class FileReaderFactory {

    @Resource
    private MarkdownReader markdownReader;
    @Resource
    private TxtReader txtReader;
    @Resource
    private PdfReader pdfReader;

    // 修复：参数明确指定为spring资源接口，不再需要强制强转
    public List<Document> readFile(String fileName, org.springframework.core.io.Resource resource, Map<String, Object> metadatas){
        String ext = StringUtils.lowerCase(FilenameUtils.getExtension(fileName));
        FileDocumentReader reader = switch (ext){
            case "md" -> markdownReader;
            case "txt" -> txtReader;
            case "pdf" -> pdfReader;
            default -> throw new IllegalArgumentException("不支持的文件格式: " + ext);
        };
        return reader.load(resource, metadatas);
    }
}