package com.yupi.yuaiagent.agent.model;

import cn.hutool.core.util.StrUtil;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.agent.event.AgentEvent;
import com.yupi.yuaiagent.agent.strategy.AgentLoopDetector;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Slf4j
@Data

public abstract class BaseAgent {

    private String name;

    private String SystemPrompt;
    private String nextStepPrompt;

    private AgentState state = AgentState.IDLE;
    private int maxStep = 20;
    private int curStep = 0;

    private List<Message> messageList = new ArrayList<>();

//    如果 BaseAgent 不是 Bean，可以在子类实例化时通过 Setter 传入
    private AgentLoopDetector loopDetector;

    private ChatClient chatClient;

    private SseEmitter currentEmitter;

    private Consumer<List<Message>> finishCallback;

    /*
    * Agent loop 逻辑
    * */
    public String run(String userPrompt){
        if(state != AgentState.IDLE){
//            怎么定义报错异常的try Catch，不应该直接return 嘛
//            是直接throw 出来的
            throw new RuntimeException("Cannot run agent from state: " + this.state);
        }
        if (StrUtil.isBlank(userPrompt)) {
            throw new RuntimeException("Cannot run agent with Empty user prompt: " );
        }
        state = AgentState.RUNNING;
        messageList.add(new UserMessage(userPrompt));

//        result 是每一次agent的回答，和message区分开来
        List<String> resultList = new ArrayList<>();

//        记录连续陷入死循环的次数
        int stuckCount = 0 ;
        try {
            for(int i = 0; i < maxStep&& state != AgentState.FINISHED; i++) {
                int stepNumber = i + 1;
                curStep = stepNumber;
                log.info("Executing step " + stepNumber + "/" + maxStep);

//                进入下一步之前检查历史记录看是否已经卡住
                if(loopDetector!=null && loopDetector.isStuck(messageList)){
                    stuckCount++;
                    log.warn("检测到 Agent 陷入死循环，当前卡顿级别: {}", stuckCount);
                    if (stuckCount == 1) {
                        // 向记忆中追加警告，引导模型改变思路
                        String warning = "【系统指令】：检测到你正在重复上一步的无效动作。请退后一步，更换策略，或者调用 ask_human 工具寻求人类帮助。";

                        // 直接作为 UserMessage 塞入上下文
                        messageList.add(new UserMessage(warning));

                    }
                }else if (stuckCount >= 2) {
                    // 即使给了警告还是死循环，直接抛出异常中断当前任务
                    log.error("Agent 连续多次卡顿，触发硬熔断机制！");
                    throw new RuntimeException("Agent 彻底陷入死循环，任务强制终止，请检查工具逻辑或转交人工。");
                }else{
                    // 如果发现本次没有陷入循环（比如被软干预拉回正轨了），重置计数器
                    stuckCount = 0 ;
                }
                // 执行的单步逻辑
                String stepResult = step();
                String result = "Step" + stepNumber + stepResult;
                resultList.add(result);
            }
            if(curStep>=maxStep){
                state = AgentState.FINISHED;
                resultList.add("Terminated: Reached max steps (" + maxStep + ")");
            }
            return String.join("\n", resultList);
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("Error executing agent", e);
            return "执行错误" + e.getMessage();
        }finally {
            if (finishCallback != null) {
                finishCallback.accept(this.messageList);
            }
            this.cleanup();
        }

    }
    /*
     * 单步执行的方法
     * */
    public abstract String step();

    protected void cleanup() {
        this.currentEmitter = null;
    }

    /*
    * 运行（流式输出）,这里无需return了，因为结果已经不断输出了
    *
    * */
    public SseEmitter runStream(String userPrompt){
//        创建一个超时时间较长的SseEmitter

        SseEmitter emitter = new SseEmitter(300000L);
        this.currentEmitter = emitter;
        CompletableFuture.runAsync(()->{
            /*
            * 使用线程异步处理，避免阻塞主线程
            * 异常报错修改
            * */

            try {
                if(state != AgentState.IDLE){
                    sendEvent(emitter, AgentEvent.error("无法从状态运行代理: " + this.state));
                    emitter.complete();
                    return;
                }

                if (StrUtil.isBlank(userPrompt)) {
                    sendEvent(emitter, AgentEvent.error("不能使用空提示词运行代理"));
                    emitter.complete();
                    return;
                }
            } catch (Exception e) {
                emitter.completeWithError(e);
            }


            state = AgentState.RUNNING;
            messageList.add(new UserMessage(userPrompt));

//        result 是每一次agent的回答，和message区分开来
            List<String> resultList = new ArrayList<>();

//        记录连续陷入死循环的次数
            int stuckCount = 0 ;
            try {
                for(int i = 0; i < maxStep&& state != AgentState.FINISHED; i++) {
                    int stepNumber = i + 1;
                    curStep = stepNumber;
                    log.info("Executing step " + stepNumber + "/" + maxStep);

//                进入下一步之前检查历史记录看是否已经卡住
                    if(loopDetector!=null && loopDetector.isStuck(messageList)){
                        stuckCount++;
                        log.warn("检测到 Agent 陷入死循环，当前卡顿级别: {}", stuckCount);
                        if (stuckCount == 1) {
                            // 向记忆中追加警告，引导模型改变思路
                            String warning = "【系统指令】：检测到你正在重复上一步的无效动作。请退后一步，更换策略，或者调用 ask_human 工具寻求人类帮助。";

                            // 直接作为 UserMessage 塞入上下文
                            messageList.add(new UserMessage(warning));

                        }
                    }else if (stuckCount >= 2) {
                        // 即使给了警告还是死循环，直接抛出异常中断当前任务
                        log.error("Agent 连续多次卡顿，触发硬熔断机制！");
                        throw new RuntimeException("Agent 彻底陷入死循环，任务强制终止，请检查工具逻辑或转交人工。");
                    }else{
                        // 如果发现本次没有陷入循环（比如被软干预拉回正轨了），重置计数器
                        stuckCount = 0 ;
                    }
                    // 执行的单步逻辑
                    /*
                     * 输出当前每一步的结果到sse
                     * 具体事件交给 ToolCallAgent 发
                     * */
                    sendEvent(emitter, AgentEvent.stepStart(stepNumber));

                    String stepResult = step();
                    String result = "Step" + stepNumber + stepResult;
                    resultList.add(result);



                }
                if(curStep>=maxStep){
                    state = AgentState.FINISHED;
                    resultList.add("Terminated: Reached max steps (" + maxStep + ")");
                    sendEvent(emitter, AgentEvent.finalAnswer(curStep, "执行结束: 达到最大步骤 (" + maxStep + ")"));
                }
                emitter.complete();

            } catch (Exception e) {
                state = AgentState.ERROR;
                log.error("Error executing agent", e);
                try {
                    sendEvent(emitter, AgentEvent.error("执行错误: " + e.getMessage()));
                    emitter.complete();
                } catch (IOException ex) {
                    emitter.completeWithError(ex);
                }

            }finally {
                if (finishCallback != null) {
                    finishCallback.accept(this.messageList);
                }
                this.cleanup();
            }

        });

//        设置超时回调

        emitter.onTimeout(() -> {
            this.state = AgentState.ERROR;
            this.cleanup();
            log.warn("SSE connection timed out");
        });

        emitter.onCompletion(() -> {
            if (this.state == AgentState.RUNNING) {
                this.state = AgentState.FINISHED;
            }
            this.cleanup();
            log.info("SSE connection completed");
        });

        return emitter;

    }

    private final ObjectMapper objectMapper = new ObjectMapper();

    protected void sendEvent(SseEmitter emitter, AgentEvent event) throws IOException {
        emitter.send(SseEmitter.event()
                .name(event.getType())
                .data(objectMapper.writeValueAsString(event)));
    }

    /*
    * 发送事件的函数为后面准备
    * */
    protected void publishEvent(AgentEvent event) {
        if (currentEmitter == null) {
            return;
        }
        try {
            sendEvent(currentEmitter, event);
        } catch (IOException e) {
            log.error("发送 Agent 事件失败", e);
        }
    }


}
