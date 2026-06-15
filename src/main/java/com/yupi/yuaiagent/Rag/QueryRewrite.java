package com.yupi.yuaiagent.Rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.stereotype.Component;


/*
* 查询重写：把查询转换成更适合的查询，这个是单个查询对应单个查询，
* 而查询扩展是多个查询对应多个查询（区别），所以查询扩展还需要文档合并器DocumentJoiner
* */
@Component
public class QueryRewrite {

    private QueryTransformer queryTransformer;

    public QueryRewrite(ChatModel dashscopeChatModel){
        ChatClient.Builder builder = ChatClient.builder(dashscopeChatModel);
        queryTransformer = RewriteQueryTransformer.builder()
                .chatClientBuilder(builder)
                .build();
    }

    /*
    * 执行查询重写
    *
    * */
    public String doQueryRewrite(String prompt) {
        Query query = new Query(prompt);
//        执行查询重写
        Query transformedQuery = queryTransformer.transform(query);
//          输出重写后的查询
        return transformedQuery.text();
    }


}
