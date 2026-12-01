package com.stockflow.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.ai.AssistantService;
import com.stockflow.ai.dto.AssistantChatRequest;
import com.stockflow.ai.dto.AssistantResponse;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/assistant")
@Tag(name = "Assistente")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/chat")
    public AssistantResponse chat(@Valid @RequestBody AssistantChatRequest request) {
        return assistantService.chat(request.question());
    }
}
