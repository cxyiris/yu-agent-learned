package com.yupi.yuaiagent.agent.session;


import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
* 会话管理器。
*
* 作用：按照 chatId 保存和读取每个 YuManus 会话的上下文消息。
* 为什么需要它：
*     每次调用 Manus 接口时，通常会创建一个新的 YuManus 实例。
*     如果不保存历史消息，新的 YuManus 就无法记住上一轮对话内容和工具调用结果。
*     通过 chatId 区分不同会话，可以让多个用户或多个任务互不影响。
* 当前实现是内存版：
*     优点：简单、速度快，适合开发和演示。
*     缺点：应用重启后会话会丢失。
*     后续可以替换为 MySQL、Redis 或文件存储，实现持久化会话。
*
*
* */

@Component
public class ManusSessionManager {

    private final Map<String, List<Message>> sessionMessageMap = new ConcurrentHashMap<>();

    public List<Message> getMessages(String chatId) {
        return new ArrayList<>(sessionMessageMap.getOrDefault(chatId, new ArrayList<>()));
    }

    public void saveMessages(String chatId, List<Message> messages) {
        sessionMessageMap.put(chatId, new ArrayList<>(messages));
    }

    public void clearSession(String chatId) {
        sessionMessageMap.remove(chatId);
    }

}
