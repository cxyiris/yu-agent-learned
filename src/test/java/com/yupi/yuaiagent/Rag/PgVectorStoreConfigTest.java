package com.yupi.yuaiagent.Rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class PgVectorStoreConfigTest {
    @Resource
    VectorStore pgVectorVectorStore;    // 注意大写的 P

    @Test
    void test() {
        List<Document> documents = List.of(
                new Document("你在学习编程", Map.of("meta1", "meta1")),
                new Document("java是一个很好的编程语言"),
                new Document("你会很有钱", Map.of("meta2", "meta2")));

        pgVectorVectorStore.add(documents);

        List<Document> results = pgVectorVectorStore.similaritySearch(SearchRequest.builder().query("spring 框架").topK(5).build());
        Assertions.assertNotNull(results);
    }
}