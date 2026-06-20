package com.quanxiaoha.airobot.controller;

import com.google.common.collect.Lists;
import com.quanxiaoha.airobot.advisor.CustomChatMemoryAdvisor;
import com.quanxiaoha.airobot.advisor.CustomStreamLoggerAndMessage2DBAdvisor;
import com.quanxiaoha.airobot.advisor.CustomerServiceAdvisor;
import com.quanxiaoha.airobot.advisor.NetworkSearchAdvisor;
import com.quanxiaoha.airobot.aspect.ApiOperationLog;
import com.quanxiaoha.airobot.domain.mapper.ChatMessageMapper;
import com.quanxiaoha.airobot.model.vo.chat.*;
import com.quanxiaoha.airobot.model.vo.customerService.*;
import com.quanxiaoha.airobot.service.ChatService;
import com.quanxiaoha.airobot.service.CustomerService;
import com.quanxiaoha.airobot.service.SearXNGService;
import com.quanxiaoha.airobot.service.SearchResultContentFetcherService;
import com.quanxiaoha.airobot.utils.PageResponse;
import com.quanxiaoha.airobot.utils.Response;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import com.quanxiaoha.airobot.utils.JsonUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * @Author: 犬小哈
 * @Date: 2025/5/22 12:25
 * @Version: v1.0.0
 * @Description: AI 客服
 **/
@RestController
@RequestMapping("/customer-service")
@Slf4j
public class AiCustomerServiceController {

    @Resource
    private CustomerService customerService;
    @Resource
    private VectorStore vectorStore;
    @Value("${spring.ai.openai.base-url}")
    private String baseUrl;
    @Value("${spring.ai.openai.api-key}")
    private String apiKey;
    @Value("${customer-service.model}")
    private String model;
    @Value("${customer-service.temperature}")
    private Double temperature;
    /**
     * 问答 MD 文件上传
     * @param file
     * @return
     */
    @PostMapping(value = "/md/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Response<?> uploadMarkdownFile(@RequestPart(value = "file", required = false) MultipartFile file) {
        return customerService.uploadFile(file);
    }

    @PostMapping("/md/delete")
    @ApiOperationLog(description = "删除问答文件")
    public Response<?> deleteFile(@RequestBody @Validated DeleteFileReqVO deleteFileReqVO){
        return customerService.deleteFile(deleteFileReqVO);
    }

    /**
     * 问答文件分页查询
     * @param findFilePageListReqVO
     * @return
     */
    @PostMapping("/md/list")
    @ApiOperationLog(description = "问答文件分页查询")
    public PageResponse<FindFilePageListRspVO> findFilePageList(@RequestBody @Validated FindFilePageListReqVO findFilePageListReqVO){
        return customerService.findFilePageList(findFilePageListReqVO);
    }

    @PostMapping("/md/update")
    @ApiOperationLog(description = "修改问答文件信息")
    public Response<?> updateFile(@RequestBody @Validated UpdateFileReqVO updateFileReqVO){
        return customerService.updateFile(updateFileReqVO);
    }

    /**
     * 流式对话
     * @return
     */
    @PostMapping(value = "/completion", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiOperationLog(description = "AI 智能客服对话")
    public Flux<String> chat(@RequestBody @Validated AiCustomerServiceChatReqVO aiChatReqVO) {
        // 用户消息
        String userMessage = aiChatReqVO.getMessage();

        // 构建 ChatModel
        ChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(baseUrl)
                        .apiKey(apiKey)
                        .build())
                .build();

        // 动态设置调用的模型名称、温度值
        ChatClient.ChatClientRequestSpec chatClientRequestSpec = ChatClient.create(chatModel)
                .prompt()
                .options(OpenAiChatOptions.builder()
                        .model(model)
                        .temperature(temperature)
                        .build())
                .user(userMessage); // 用户提示词

        // Advisor 集合
        List<Advisor> advisors = Lists.newArrayList();
        advisors.add(new CustomerServiceAdvisor(vectorStore)); // 检索向量库，组合增强提示词

        // 应用 Advisor 集合
        chatClientRequestSpec.advisors(advisors);

        // 流式输出：每一段文本包装为JSON对象返回
        return chatClientRequestSpec
                .stream()
                .content()
                .map(chunk -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("chunk", chunk);
                    return JsonUtil.toJsonString(map);
                });
    }
}
