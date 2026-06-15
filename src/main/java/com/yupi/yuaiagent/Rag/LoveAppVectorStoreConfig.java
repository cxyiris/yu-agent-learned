package com.yupi.yuaiagent.Rag;


import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import jakarta.annotation.Resource;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformer.KeywordMetadataEnricher;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;


/*
* 在应用启动时，构造一个包含了 Markdown 文档内容的向量存储库（VectorStore），并把它注册为 Spring Bean，供后续检索使用
* 实现初始化向量数据库并且保存文档的方法
*
* 返回向量数据库
*
* */
@Configuration
public class LoveAppVectorStoreConfig {
    @Resource
    private LoveAppDocumentLoader loveAppDocumentLoader;
    @Resource
    private MyKeywordEnricher myKeywordEnricher;

    @Bean
    VectorStore loveAppVectorStore(EmbeddingModel dashscopeEmbeddingModel){
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel)
                .build();
//        文档加载
        List<Document> documentList = loveAppDocumentLoader.loadMarkdown();
//        自动补充关键词元信息
        List<Document> documents = myKeywordEnricher.enrichDocuments(documentList);
        simpleVectorStore.add(documents);
        return simpleVectorStore;
    }
}
