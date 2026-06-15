package com.yupi.yuaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

//@Component
//public class Ollamainvoke implements CommandLineRunner {
//    @Resource
//    private ChatModel ollamaChatModel;
//
//    @Override
//    public void run(String... args){
//        AssistantMessage message = ollamaChatModel.call(new Prompt("你好我是cxy"))
//                .getResult()
//                .getOutput();
//        System.out.println(message.getText());
//    }
//}
