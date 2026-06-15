package com.yupi.yuaiagent.agent.model;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;

import com.yupi.yuaiagent.agent.event.AgentEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.stream.Collectors;

/*
*
* ToolCallAgent 负责实现‌工具调用能力，继承自 ReActAgent，具体实现了 think 和 act 两个抽象方法。
*
* */
@EqualsAndHashCode(callSuper = true)
@Slf4j
@Data
public class ToolCallAgent extends ReActAgent{
//    可用的工具
    private final ToolCallback[] availableTools;
//  保存工具调用的响应结果，哪些调用的工具
    private ChatResponse toolCallResponse;
//spring AI 的 工具调用管理者
    private final ToolCallingManager toolCallingManager;
//  禁用springAI内部的工具调用机制，自己维护选项和消息上下文
    private final ChatOptions chatOptions;

    public ToolCallAgent(ToolCallback[] availableTools){
        super();
        this.availableTools=availableTools;
        this.toolCallingManager = ToolCallingManager.builder().build();
        this.chatOptions = DashScopeChatOptions.builder()
                .withProxyToolCalls(true)  // 不让spring代理，自己控制什么时候进行工具调用
                .build();
    }
//    上述均是这个agent实现方法的初始化

    @Override
    public boolean think() {
//        检验提示词
        if(getNextStepPrompt() != null && !getNextStepPrompt().isEmpty()){
            UserMessage userMessage = new UserMessage(getNextStepPrompt());
            getMessageList().add(userMessage);
        }
        Prompt prompt = new Prompt(getMessageList(),chatOptions);
        try {
//        调用大模型得到响应
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .tools(availableTools)
                    .call()
                    .chatResponse();
            this.toolCallResponse = chatResponse;
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();

            String result = assistantMessage.getText();
            if (result == null) {
                result = "";
            }

            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();
            if (StrUtil.isNotBlank(result)) {
                publishEvent(AgentEvent.thinking(getCurStep(), result));
            }


            //        这段代码的用途是把 LLM 要求调用的工具清单转换成可读字符串，然后打印到日志里，
            //        纯粹为了调试和观测，对业务逻辑没有任何影响（可省略）
            log.info(getName() + "的思考: " + result);
            log.info(getName() + "选择了 " + toolCallList.size() + " 个工具来使用");
            String toolCallInfo = toolCallList.stream()
                    .map(toolCall -> String.format("工具名称：%s\n参数：%s",
                            toolCall.name(),
                            toolCall.arguments())
                    )
                    .collect(Collectors.joining("\n\n"));
            log.info(toolCallInfo);


            if(toolCallList.isEmpty()){
    //            没有工具调用的时候直接加入模型上下文，否则要在act里面加上工具调用后的结果再加入上下文
                getMessageList().add(assistantMessage);
                publishEvent(AgentEvent.finalAnswer(getCurStep(), result));
                return false;
            }else{
                publishEvent(AgentEvent.toolCall(getCurStep(), toolCallInfo));
                return true;
            }
        } catch (Exception e) {
            log.error(getName() + "的思考过程遇到了问题: " + e.getMessage());
            publishEvent(AgentEvent.error("思考过程出错: " + e.getMessage()));
            getMessageList().add(
                    new AssistantMessage("处理时遇到错误: " + e.getMessage()));
            return false;
        }

    }

    @Override
    public String act() {
        if(!toolCallResponse.hasToolCalls()){
            return "没有工具调用";
        }
//        调用工具
        Prompt prompt = new Prompt(getMessageList(), chatOptions);
//        我们这里没有像python 一样自定义循环使用，直接使用已经维护好的函数
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, toolCallResponse);
//        记录上下文，toolExecutionResult.conversationHistory()方法自动把消息拼接到上下文中,能够得到之前的message拼接加入这个工具运行之后的message
//        已经拼接好了，直接重新set就好了，不用add
        setMessageList(toolExecutionResult.conversationHistory());
//        最新的工具调用的结果应该是最后一条，从toolExecutionResult.conversationHistory()源码中也可以看出
//           Hutool 工具库 获取集合（List、Set、Queue 等）的最后一个元素。
//        本来add的就是下面的message的子类，所以强制转型回去
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) CollUtil.getLast(toolExecutionResult.conversationHistory());
        String results = toolResponseMessage.getResponses().stream()
                .map(response-> "工具 " + response.name() + " 完成了它的任务！结果: " + response.responseData())
                .collect(Collectors.joining("\n"));

        boolean match = toolResponseMessage.getResponses().stream().anyMatch(response -> "doTerminate".equals(response.name()));
        if(match){
            setState(AgentState.FINISHED);
        }
        log.info(results);
        publishEvent(AgentEvent.toolResult(getCurStep(), results));
        return results;
    }
}
