package com.charge.backend.controller;

import com.charge.backend.assistant.GeminiClient;
import com.charge.backend.dto.AssistantDtos.ChatRequest;
import com.charge.backend.dto.AssistantDtos.ChatResponse;
import com.charge.backend.dto.AssistantDtos.StatusResponse;
import com.charge.backend.security.CurrentUser;
import com.charge.backend.service.AssistantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COACH')")
public class AssistantController {

    private final AssistantService assistantService;
    private final GeminiClient gemini;

    /** Dit à l'app si l'assistant est utilisable (clé Gemini présente sur le serveur). */
    @GetMapping("/status")
    public StatusResponse status() {
        return new StatusResponse(gemini.isConfigured(), gemini.model());
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return assistantService.chat(CurrentUser.id(), request);
    }
}
