package com.doctorai.assistant.controller;

import com.doctorai.assistant.dto.ChatRequest;
import com.doctorai.assistant.dto.ChatResponse;
import com.doctorai.assistant.service.DoctorRagService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin
public class ChatController {

    @Autowired
    private DoctorRagService doctorRagService;

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        String reply = doctorRagService.chat(request.sessionId(), request.message());
        return new ChatResponse(request.sessionId(), reply);
    }
}
