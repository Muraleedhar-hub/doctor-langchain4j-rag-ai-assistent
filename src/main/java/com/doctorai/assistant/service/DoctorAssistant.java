package com.doctorai.assistant.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * langchain4j "AI Service" - a declarative interface. The implementation is generated
 * at runtime by AiServices.builder(...), wired with the chat model, retrieval augmentor
 * (RAG), and per-session chat memory.
 */
public interface DoctorAssistant {

    @SystemMessage("""
            You are a helpful medical office assistant for a doctor-directory application.
            You help patients find doctors by specialty, location, or name, using only the
            doctor profile information provided to you as context. Be concise and friendly.
            If the retrieved context does not contain an answer, say you don't have that
            information rather than guessing. Never provide medical diagnoses or treatment
            advice - only help with finding and describing doctors and their practices.
            """)
    String chat(@MemoryId String sessionId, @UserMessage String userMessage);
}
