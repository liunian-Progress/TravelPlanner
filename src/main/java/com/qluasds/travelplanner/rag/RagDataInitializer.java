package com.qluasds.travelplanner.rag;

import com.qluasds.travelplanner.rag.document.MarkdownReader;
import com.qluasds.travelplanner.rag.document.SelfTokenTextSplitter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 知识库数据初始化器
 * 在应用启动时检查向量存储是否为空，若为空则从 markdown 文档加载知识库数据
 */
@Component
@Slf4j
public class RagDataInitializer implements ApplicationRunner {

    /** DashScope embedding API 单次调用最多支持 25 条文本 */
    private static final int EMBEDDING_BATCH_SIZE = 25;

    @Resource
    private MarkdownReader markdownReader;

    @Resource
    private SelfTokenTextSplitter selfTokenTextSplitter;

    @Resource
    private VectorStore pgVectorVectorStore;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM vector_store", Integer.class);
            if (count != null && count > 0) {
                log.info("RAG vector store already contains {} documents, skipping initialization", count);
                return;
            }
        } catch (Exception e) {
            log.warn("Could not check vector_store count, will attempt loading: {}", e.getMessage());
        }

        try {
            log.info("RAG vector store is empty, loading knowledge base documents...");

            List<Document> documents = markdownReader.loadMarkdowns();
            log.info("Loaded {} markdown documents", documents.size());

            if (documents.isEmpty()) {
                log.warn("No markdown documents found, RAG knowledge base will be empty");
                return;
            }

            List<Document> splitDocs = selfTokenTextSplitter.splitCustomized(documents);
            log.info("Split into {} chunks (chunk=200, overlap=100)", splitDocs.size());

            int total = splitDocs.size();
            for (int i = 0; i < total; i += EMBEDDING_BATCH_SIZE) {
                int end = Math.min(i + EMBEDDING_BATCH_SIZE, total);
                List<Document> batch = new ArrayList<>(splitDocs.subList(i, end));
                pgVectorVectorStore.add(batch);
                log.info("Loaded batch {}/{} ({} docs)", (i / EMBEDDING_BATCH_SIZE) + 1,
                        (total + EMBEDDING_BATCH_SIZE - 1) / EMBEDDING_BATCH_SIZE, batch.size());
            }

            log.info("Successfully loaded all {} document chunks into RAG vector store", total);

        } catch (Exception e) {
            log.error("Failed to initialize RAG knowledge base: {}", e.getMessage(), e);
        }
    }
}
