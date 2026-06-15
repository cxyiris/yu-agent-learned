package com.yupi.yuaiagent.chatMemory;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.memory.ChatMemory;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MysqlChatMemory implements ChatMemory {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public MysqlChatMemory(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper){
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        // 核心逻辑：将 Message 对象转为 JSON 字符串存入数据库
        String sql ="INSERT INTO chat_history(conversation_id, content) Values (?,?)";
        for(Message msg:messages){
            try {
                // 使用 ObjectMapper 序列化为 JSON
                String jsonStr = objectMapper.writeValueAsString(msg);
                jdbcTemplate.update(sql, conversationId, jsonStr);
            } catch (JsonProcessingException e) {
                throw new RuntimeException("序列化聊天记录失败", e);
            }
        }

    }

    @Override
    public List<Message> get(String conversationId, int lastN) {
        // 核心逻辑：从数据库查出最新的 N 条 JSON 记录，反序列化为 Message 对象
        String sql = "select content from chat_history where conversation_id = ? ORDER BY id DESC LIMIT ?";
        List<String> jsons = jdbcTemplate.queryForList(sql, String.class, conversationId, lastN);
        List<Message> result = new ArrayList<>();
        // 注意：数据库查出来是倒序的（最新的在最前），如果 AI 需要正序上下文，我们需要倒序遍历或反转
        for (int i = jsons.size() - 1; i >= 0; i--) {
            String json = jsons.get(i);
            try {
                // 【核心逻辑】：将 JSON 解析为通用树结构，判断其角色类型
                JsonNode rootNode = objectMapper.readTree(json);
                String messageType = rootNode.path("messageType").asText();
                String textContent = rootNode.path("content").asText();

                // 根据 messageType 还原出真实的子类对象
                switch (messageType) {
                    case "USER":
                        result.add(new UserMessage(textContent));
                        break;
                    case "ASSISTANT":
                        result.add(new AssistantMessage(textContent));
                        break;
                    case "SYSTEM":
                        result.add(new SystemMessage(textContent));
                        break;
                    default:
                        // 兜底策略：如果是不认识的类型，作为普通用户消息处理或忽略
                        result.add(new UserMessage(textContent));
                }
            } catch (JsonProcessingException e) {
                throw new RuntimeException("反序列化聊天记录失败", e);
            }
        }
        return result;
    }

    @Override
    public void clear(String conversationId) {
        String sql = "DELETE FROM chat_history WHERE conversation_id = ?";
        jdbcTemplate.update(sql, conversationId);
    }
}
