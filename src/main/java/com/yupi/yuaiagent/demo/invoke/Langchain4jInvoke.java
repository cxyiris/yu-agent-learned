package com.yupi.yuaiagent.demo.invoke;

import dev.langchain4j.community.model.dashscope.QwenChatModel;

public class Langchain4jInvoke {
    public static void main(String[] args) {
        QwenChatModel qwenChatModel = QwenChatModel.builder()
                .apiKey(TestApiKey.getApiKey())
                .modelName("qwen-max")
                .build();
        String chat = qwenChatModel.chat("我是cxy，我在学习");
        System.out.println(chat);
    }
}
