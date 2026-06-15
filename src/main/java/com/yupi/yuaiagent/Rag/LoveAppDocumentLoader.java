package com.yupi.yuaiagent.Rag;

import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/*
*
* 要对自己准备好的知识库文档进行处理，然后保存到向量数据库中。这个过程俗称 ETL
* */

@Component
@Slf4j
public class LoveAppDocumentLoader {
    private final ResourcePatternResolver resourcePatternResolver;
//    private final Resource[] resource;

    public LoveAppDocumentLoader(ResourcePatternResolver resourcePatternResolver){
        this.resourcePatternResolver = resourcePatternResolver;
    }
//    public LoveAppDocumentLoader(@Value("classpath:document/*.md")Resource[] resource){
//        this.resource = resource;
//    }

    List<Document> loadMarkdown() {
        List<Document> allDocuments = new ArrayList<>();

        try {
            Resource[] resources = resourcePatternResolver.getResources("classpath:document/*.md");
            for (Resource resource : resources){
                String filename = resource.getFilename();
                String statue = filename.substring(filename.length() - 6, filename.length() - 4);
                MarkdownDocumentReaderConfig readerConfig = MarkdownDocumentReaderConfig.builder()
                        .withHorizontalRuleCreateDocument(true)
                        .withIncludeBlockquote(false)//是否读取代码块、引用块等
                        .withIncludeCodeBlock(false)
                        .withAdditionalMetadata("filename", filename)
                        .withAdditionalMetadata("statue",statue)
                        .build();
                MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, readerConfig);
                allDocuments.addAll(reader.get());// Markdown 文件解析、过滤、切割后产生的一个个
            }

        } catch (IOException e) {
            log.error("文档加载失败",e);
        }
        return allDocuments;
    }
}
