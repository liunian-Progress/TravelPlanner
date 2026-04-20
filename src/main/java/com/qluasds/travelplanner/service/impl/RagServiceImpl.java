package com.qluasds.travelplanner.service.impl;

import com.qluasds.travelplanner.rag.retriever.QueryRewriter;
import com.qluasds.travelplanner.service.api.RagService;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import static org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID;

@Service
public class RagServiceImpl implements RagService {
    @Resource
    private ChatClient chatClient;

    @Resource
    private QueryRewriter queryRewriter;

    @Resource
    private VectorStore pgVectorVectorStore;


    @Override
    public Flux<String> doChatWithRagQuery(String message, String chatId) {
        // 使用查询改写器对用户输入的消息进行改写
        String rewriteMessage = queryRewriter.doQueryRewrite(message);

        return chatClient
                .prompt()
                // 使用改写后的查询
                .user(rewriteMessage)
                .advisors(spec -> spec.param(CONVERSATION_ID, chatId))
                .advisors(
                        QuestionAnswerAdvisor.builder(pgVectorVectorStore)
                                .searchRequest(SearchRequest.builder().similarityThreshold(0.5).topK(3).build())
                                .build()
                )
                .stream()
                .content();
    }

}
