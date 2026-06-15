package com.yupi.yuaiagent.Rag;


import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Component;

/*
* 自定义的检索增强器工厂：创建一个检索增强器，用于根据指定的状态（statue）过滤向量数据库中的文档，并返回匹配的文档列表。
* */

@Component
@Slf4j
public class LoveAppRagCustomAdvisorFactory {
    public static Advisor createRagCustomAdvisor(VectorStore vectorStore,String statue){
        Filter.Expression expression = new FilterExpressionBuilder()
                .eq("statue", statue)
                .build();
        DocumentRetriever documentRetriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .filterExpression(expression)
                .similarityThreshold(0.5)
                .topK(3) //返回文档数量
                .build();
        return RetrievalAugmentationAdvisor.builder()
                .documentRetriever(documentRetriever)
                .queryAugmenter(ContextualQueryAugmenterFactory.createInstance())
                .build();
    }
}
