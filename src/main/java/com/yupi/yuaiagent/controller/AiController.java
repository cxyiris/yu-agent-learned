package com.yupi.yuaiagent.controller;

import com.yupi.yuaiagent.agent.model.YuManus;
import com.yupi.yuaiagent.agent.session.ManusSessionManager;
import com.yupi.yuaiagent.agent.strategy.AgentLoopDetector;
import com.yupi.yuaiagent.app.LoveApp;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private LoveApp loveApp;

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;


    /*
    * 同步调用的接口
    *
    * */
    @GetMapping("/love_app/chat/sync")
    public String doChatWithLoveAppSync(String message, String chatId) {
        return loveApp.doChat(message, chatId);
    }

    /*
    * SSE流式调用ai大师应用
    *
    * */
    @GetMapping(value = "/love_app/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithLoveAppSSE(String message, String chatId) {
        return loveApp.doChatByStream(message, chatId);
    }


    @GetMapping("/love_app/chat/sse/emitter")
    public SseEmitter doChatWithLoveAppSseEmitter(String message, String chatId) {

        SseEmitter emitter = new SseEmitter(180000L);// 超时3分钟
//      获取Flux响应式数据流并且直接通过订阅推送给Ssemitter
        loveApp.doChatByStream(message, chatId)
                .subscribe(

                        chunk -> {
                            try {
                                emitter.send(chunk);
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        },
                        emitter::completeWithError,
                        emitter::complete
                );

        return emitter;
    }

    @Resource
    private AgentLoopDetector agentLoopDetector;

    @Resource
    private ManusSessionManager manusSessionManager;

    @GetMapping("/manus/chat")
    public SseEmitter doChatWithManus(String message, String chatId) {
        if (chatId == null || chatId.isBlank()) {
            chatId = "default";
        }
        YuManus yuManus = new YuManus(allTools, dashscopeChatModel, agentLoopDetector);
        yuManus.setMessageList(manusSessionManager.getMessages(chatId));
        String finalChatId = chatId;
        yuManus.setFinishCallback(messages -> {
            manusSessionManager.saveMessages(finalChatId, messages);
        });

        return yuManus.runStream(message);
    }
    /*
    *
    * 清空会话接口
    * */
    @GetMapping("/manus/chat/clear")
    public String clearManusChat(String chatId) {
        if (chatId == null || chatId.isBlank()) {
            return "chatId cannot be empty";
        }
        manusSessionManager.clearSession(chatId);
        return "ok";
    }
}
