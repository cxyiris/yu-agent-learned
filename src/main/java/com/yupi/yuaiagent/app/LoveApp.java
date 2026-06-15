package com.yupi.yuaiagent.app;

import com.yupi.yuaiagent.Rag.LoveAppRagCustomAdvisorFactory;
import com.yupi.yuaiagent.Rag.QueryRewrite;
import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;
import com.yupi.yuaiagent.chatMemory.FileBaseChatMemory;
import com.yupi.yuaiagent.chatMemory.MysqlChatMemory;
import com.yupi.yuaiagent.tools.ToolRegistration;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;

@Component
@Slf4j

public class LoveApp {

    private  final ChatClient  chatClient;
//    private  final String SYSTEM_PROMPT = "扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。" +
//            "围绕单身、恋爱、已婚三种状态提问：单身状态询问社交圈拓展及追求心仪对象的困扰；" +
//            "恋爱状态询问沟通、习惯差异引发的矛盾；已婚状态询问家庭责任与亲属关系处理的问题。" +
//            "引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。熟练调用各种工具，满足用户的所有需求。";
//    private  final String SYSTEM_PROMPT = "你是一个多功能助手，必须根据用户的需求选择调用工具";

    private  final String SYSTEM_PROMPT ="扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。围绕单身、恋爱、已婚三种状态提问：" +
            "单身状态询问社交圈拓展及追求心仪对象的困扰；恋爱状态询问沟通、习惯差异引发的矛盾；" +
            "已婚状态询问家庭责任与亲属关系处理的问题。引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。" +
            "你同时拥有运行代码、网络搜索、图片查找、日程管理等多种外部工具。请注意，用户的输入可能包含多种不同意图，" +
            "只要用户的需求可以通过调用你身上的任何工具来更好地解决（例如让寻找视觉内容、查阅实时信息、计算数据或记录备忘等），你就必须立即中断当前的心理问诊流程，" +
            "优先触发对应的工具为用户获取切实的结果，并在回复中直接呈现工具产出的数据或链接。严禁在用户明确向你下达工具操作指令时，依旧强行进行长篇大论的情感心理问诊。";


    /*初始化 Client */
//    jdbc以构造函数参数注入
    public LoveApp(ChatModel dashscopeChatModel,MysqlChatMemory mysqlChatMemory){
//        初始化基于文件的对话记忆
//        String dir = System.getProperty("user.dir")+"/tmp/chat-memory";
//        ChatMemory chatMemory  = new FileBaseChatMemory(dir);
//

//        chatClient = ChatClient.builder(dashscopeChatModel)
//                .defaultSystem(SYSTEM_PROMPT)
//                .defaultAdvisors(
//                        new MessageChatMemoryAdvisor(mysqlChatMemory),
//                        new MyLoggerAdvisor()
//                )
//                .build();

//        初始化基于内存的对话记忆
        ChatMemory chatMemory = new InMemoryChatMemory();
        chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory),
                        new MyLoggerAdvisor()
                )
                .build();


    }
    /*
    AI 基础对话，支持多轮对话
    * */
    public String doChat(String message, String chatId){
        ChatResponse chatResponse = chatClient.prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    /*
    * 流式输出
    * 通过 stream方法就可以返回 Flux 响应式对象
    *
    * */
    public Flux<String> doChatByStream(String message, String chatId) {
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .stream()
                .content();
    }


    /*
   恋爱报告，结构化输出
   * */

//    定义报告类
    record LoveReport(String title, List<String> suggestions) {
    }

    public LoveReport doChatWithReport(String message, String chatId){
            LoveReport loveReport = chatClient
                .prompt()
                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容为建议列表")
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .call()
                .entity(LoveReport.class);

        log.info("lovereport: {}", loveReport);
        return loveReport;
    }

    @Resource
    private VectorStore lovevectorstore;

    @Resource
    private Advisor loveAppRagCloudAdvisor;

//    @Resource
//    private VectorStore pgVectorStore;

    @Resource
    private QueryRewrite queryRewrite;

    public String doChatWithRag(String message, String chatId){
        String rewrite = queryRewrite.doQueryRewrite(message);
        ChatResponse chatResponse = chatClient.prompt()
//                使用改写后的查询
                .user(rewrite)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))

                .advisors(new MyLoggerAdvisor())
                .advisors(new QuestionAnswerAdvisor(lovevectorstore))

//                阿里云平台创建的向量库
//                .advisors(loveAppRagCloudAdvisor)

//                PGsql创建的向量数据库
//                .advisors(new QuestionAnswerAdvisor(pgVectorStore))

//          应用自定义的检索增强器=文档查询器（动态筛选）+上下文增强器（处理边界，查询为空）
//                .advisors(LoveAppRagCustomAdvisorFactory.createRagCustomAdvisor(
//                        lovevectorstore, "单身"))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    @Resource
    private ToolCallback[] allTools;

    public String doChatWithTools(String message, String chatId){

        ChatResponse response = chatClient
                .prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .advisors(new MyLoggerAdvisor())
                .tools(allTools)
                .call()
                .chatResponse();
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    @Resource
    private ToolCallbackProvider toolCallbackProvider;

    public String doChatWithMcp(String message, String chatId){

        ChatResponse response = chatClient
                .prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .advisors(new MyLoggerAdvisor())
                .tools(toolCallbackProvider)
                .call()
                .chatResponse();
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }



}
