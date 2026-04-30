package com.qluasds.travelplanner.service.impl;

import com.qluasds.travelplanner.rag.retriever.QueryRewriter;
import com.qluasds.travelplanner.service.api.RagService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import static org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID;

@Service
@Slf4j
public class RagServiceImpl implements RagService {
    @Resource
    private ChatClient chatClient;

    @Resource
    private QueryRewriter queryRewriter;

    @Resource
    private VectorStore pgVectorVectorStore;


    @Override
    public Flux<String> doChatWithRagQuery(String message, String chatId) {
        String rewriteMessage;
        try {
            rewriteMessage = queryRewriter.doQueryRewrite(message);
        } catch (Exception e) {
            log.warn("Query rewrite failed, using original query: {}", e.getMessage());
            rewriteMessage = message;
        }

        return chatClient
                .prompt()
                .user(rewriteMessage)
                .advisors(spec -> spec.param(CONVERSATION_ID, chatId))
                .advisors(
                        QuestionAnswerAdvisor.builder(pgVectorVectorStore)
                                .searchRequest(SearchRequest.builder().similarityThreshold(0.3).topK(3).build())
                                .build()
                )
                .stream()
                .content();
    }

}
