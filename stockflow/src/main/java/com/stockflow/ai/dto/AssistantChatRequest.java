package com.stockflow.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssistantChatRequest(
        @NotBlank(message = "Digite uma pergunta para o assistente.")
        @Size(max = 500, message = "A pergunta deve ter no máximo 500 caracteres.")
        String question) {
}
