package com.yupi.yuaiagent.agent.model;

import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;
import com.yupi.yuaiagent.agent.strategy.AgentLoopDetector;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class YuManus extends ToolCallAgent {
    /*
    * 因为继承ToolCallAgent，而ToolCallAgent是有构造函数的，所以那么我们子类也要继承构造函数用super，
    * 且这里注意传入的availableTools必须是已经项目里注册好的bean了,还可以用构造器增加bean的传入chatmodel（用于定义chatclient）
    * 因为我们的YuManus已经要应用，所以均要实现，不能像是之前框架定义了
    * 同时根据我们的BaseAgent里面的参数，把重要参数例如Prompt传入
    * */
    public YuManus(ToolCallback[] allTools, ChatModel dashscopeChatModel,AgentLoopDetector agentLoopDetector) {
        super(allTools);
//        设置Agent的name
        this.setName("YuManus");
        String SYSTEM_PROMPT = """  
                You are YuManus, an all-capable AI assistant, aimed at solving any task presented by the user.  
                You have various tools at your disposal that you can call upon to efficiently complete complex requests.  
                """;
        this.setSystemPrompt(SYSTEM_PROMPT);
        String NEXT_STEP_PROMPT = """  
                Based on user needs, proactively select the most appropriate tool or combination of tools.  
                For complex tasks, you can break down the problem and use different tools step by step to solve it.  
                After using each tool, clearly explain the execution results and suggest the next steps.  
                If you want to stop the interaction at any point, use the `terminate` tool/function call.  
                """;
        this.setNextStepPrompt(NEXT_STEP_PROMPT);
        this.setLoopDetector(agentLoopDetector);
//        检查BaseAgent发现还剩下chatClient没传入
//        初始化客户端
        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }

}
