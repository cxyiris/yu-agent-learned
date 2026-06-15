package com.yupi.yuaiagent.demo.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.expansion.MultiQueryExpander;
import org.springframework.stereotype.Component;

import java.util.List;
/*
* 查询扩展器demo：就是把查询的内容（用户写的比较凌乱和不规则，或者问的不够好）进行扩展，变成更符合要求的查询
* 多对多
* 查询扩展是多个查询对应多个查询（区别），所以查询扩展还需要文档合并器DocumentJoiner
* */
@Component
public class MultiQueryExpanderDemo{

    private final ChatClient.Builder builder;

    public MultiQueryExpanderDemo(ChatModel dashscopeChatModel){
        this.builder = ChatClient.builder(dashscopeChatModel);
    }

    public List<Query>  expand(String query){
        // 构建查询扩展器
        // 用于生成多个相关的查询变体，以获得更全面的搜索结果
        MultiQueryExpander queryExpander = MultiQueryExpander.builder()
                .chatClientBuilder(builder)
                .includeOriginal(false) // 不包含原始查询
                .numberOfQueries(3) // 生成3个查询变体
                .build();
        return queryExpander.expand(new Query(query));
    }


}
