package com.doctorai.assistant.service;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Builds the runtime DoctorAssistant proxy: chat model + content retriever (RAG) +
 * a chat memory keyed by session id, so each browser/API session has its own
 * conversation history (mirrors Spring AI's ChatMemory behavior from the earlier
 * Spring AI version of this project).
 */
@Service
public class DoctorRagService {

    @Autowired
    private ChatLanguageModel chatLanguageModel;

    @Autowired
    private ContentRetriever contentRetriever;

    private DoctorAssistant assistant;

    @PostConstruct
    public void init() {
        this.assistant = AiServices.builder(DoctorAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                .contentRetriever(contentRetriever)
                .chatMemoryProvider(sessionId -> MessageWindowChatMemory.withMaxMessages(20))
                .build();
    }

    public String chat(String sessionId, String message) {
        return assistant.chat(sessionId, message);
    }
}
