package com.quanxiaoha.airobot.advisor;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.google.common.collect.Lists;
import com.quanxiaoha.airobot.domain.dos.ChatMessageDO;
import com.quanxiaoha.airobot.domain.mapper.ChatMessageMapper;
import com.quanxiaoha.airobot.model.vo.chat.AiChatReqVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * @Author: 犬小哈
 * @Date: 2025/5/26 16:36
 * @Version: v1.0.0
 * @Description: 自定义对话记忆 Advisor
 **/
@Slf4j
public class CustomChatMemoryAdvisor implements StreamAdvisor{

    private final ChatMessageMapper chatMessageMapper;
    private  final AiChatReqVO aiChatReqVO;
    private final int limit;

    public CustomChatMemoryAdvisor(ChatMessageMapper chatMessageMapper, AiChatReqVO aiChatReqVO, int limit) {
        this.chatMessageMapper = chatMessageMapper;
        this.aiChatReqVO = aiChatReqVO;
        this.limit = limit;
    }

    @Override
    public int getOrder() {
        return 2; // order 值越小，越先执行
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }


    public Flux<ChatClientResponse>adviseStream(ChatClientRequest chatClientRequest,StreamAdvisorChain streamAdvisorChain){
        log.info("## 自定义聊天记忆 Advisor...");

        // 对话 UUID
        String chatUuid = aiChatReqVO.getChatId();

        // 查询数据库拉取最新的聊天消息
        List<ChatMessageDO> messages = chatMessageMapper.selectList(Wrappers.<ChatMessageDO>lambdaQuery()
                .eq(ChatMessageDO::getChatUuid, chatUuid) // 查询指定对话 UUID 下的聊天记录
                .orderByDesc(ChatMessageDO::getCreateTime) // 查询最新的消息
                .last(String.format("LIMIT %d", limit))); // 仅查询 LIMIT 条

        // 按发布时间升序排列
        List<ChatMessageDO> sortedMessages = messages.stream()
                .sorted(Comparator.comparing(ChatMessageDO::getCreateTime)) // 升序排列
                .toList();

        // 所有消息
        List<Message> messageList = Lists.newArrayList();
        // 将数据库记录转换为对应类型的消息
        for (ChatMessageDO chatMessageDO : sortedMessages) {
            // 消息类型
            String type  = chatMessageDO.getRole();
            if (Objects.equals(type, MessageType.USER.getValue())) { // 用户消息
                Message userMessage = new UserMessage(chatMessageDO.getContent());
                messageList.add(userMessage);
            } else if (Objects.equals(type, MessageType.ASSISTANT.getValue())) { // AI 助手消息
                Message assistantMessage = new AssistantMessage(chatMessageDO.getContent());
                messageList.add(assistantMessage);
            }
        }
        // 除了记忆消息，还需要添加当前用户消息
        messageList.addAll(chatClientRequest.prompt().getInstructions());

        // 构建一个新的 ChatClientRequest 请求对象
        ChatClientRequest processedChatClientRequest = chatClientRequest
                .mutate()
                .prompt(chatClientRequest.prompt().mutate().messages(messageList).build())
                .build();

        return streamAdvisorChain.nextStream(processedChatClientRequest);
    }

}
/**
 * 初始化参数：
 * 通过构造函数注入 ChatMessageMapper（数据库操作接口）、AiChatReqVO（请求参数）和 limit（限制查询条数）
 * order 值设置为了 2， 在处理链中顺序执行优先级较高。
 * adviseStream() 方法中的执行流程：
 * 从请求参数中获取对话的唯一标识 chatUuid；
 * 使用 ChatMessageMapper 查询数据库中与该对话关联的最新 limit 条消息记录，按创建时间降序排列；
 * 将查询结果按创建时间升序重新排序（保证历史消息按时间正序排列）；
 * 遍历排序后的消息记录：
 * 将 USER 类型的消息转换为 UserMessage 对象（用户消息）；
 * 将 ASSISTANT 类型的消息转换为 AssistantMessage 对象（AI 助手消息）；
 * 所有转换后的消息添加到 messageList 中；
 * 将当前请求中的原始消息（chatClientRequest.prompt().getInstructions()）追加到消息列表；
 * 构建新的 ChatClientRequest 对象，使用包含历史消息和当前消息的完整消息列表替换原始消息；
 * 调用 streamAdvisorChain.nextStream() 继续处理修改后的请求
 */