package com.atguigu.java.ai.langchain4j.config;

import com.atguigu.java.ai.langchain4j.store.MongoChatMemoryStore;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
public class XiaozhiAgentConfig {
    private static final Logger log = LoggerFactory.getLogger(XiaozhiAgentConfig.class);
    
    // 知识库目录路径
    private static final String KNOWLEDGE_DIR = "knowledge";
    
    @Autowired(required = false)
    private MongoChatMemoryStore mongoChatMemoryStore;
    
    @Bean
    ChatMemoryProvider chatMemoryProviderXiaozhi() {
        return memoryId -> MessageWindowChatMemory.builder()
        .id(memoryId)
        .maxMessages(20)
        .chatMemoryStore(mongoChatMemoryStore)
        .build();
    }
    
    /**
     * 启动时自动加载知识库到向量存储
     */
    @Bean
    CommandLineRunner loadKnowledgeBase(EmbeddingStore<TextSegment> embeddingStore, 
                                         EmbeddingModel embeddingModel) {
        return args -> {
            File knowledgeDir = new File(KNOWLEDGE_DIR);
            if (!knowledgeDir.exists() || !knowledgeDir.isDirectory()) {
                log.warn("知识库目录不存在: {}", knowledgeDir.getAbsolutePath());
                return;
            }
            
            File[] files = knowledgeDir.listFiles((dir, name) -> 
                name.endsWith(".md") || name.endsWith(".txt"));
            
            if (files == null || files.length == 0) {
                log.warn("知识库目录中没有找到文档文件");
                return;
            }
            
            log.info("开始加载知识库，共发现 {} 个文档", files.length);
            
            List<Document> documents = new ArrayList<>();
            for (File file : files) {
                try {
                    Document doc = FileSystemDocumentLoader.loadDocument(file.getAbsolutePath());
                    documents.add(doc);
                    log.info("加载文档: {}", file.getName());
                } catch (Exception e) {
                    log.error("加载文档失败: {}", file.getName(), e);
                }
            }
            
            if (!documents.isEmpty()) {
                log.info("开始将知识库文档嵌入到向量存储...");
                EmbeddingStoreIngestor.builder()
                    .embeddingStore(embeddingStore)
                    .embeddingModel(embeddingModel)
                    .build()
                    .ingest(documents);
                log.info("知识库加载完成！共加载 {} 个文档", documents.size());
            }
        };
    }

    @Bean
    ContentRetriever contentRetrieverXiaozhiPincone(EmbeddingStore<TextSegment> embeddingStore, 
                                                     EmbeddingModel embeddingModel) {
        return EmbeddingStoreContentRetriever
                .builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .maxResults(3)
                .minScore(0.7)
                .build();
    }

}
