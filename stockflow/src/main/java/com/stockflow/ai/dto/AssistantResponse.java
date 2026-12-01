package com.stockflow.ai.dto;

import java.util.List;

public record AssistantResponse(
        String answer,
        List<AssistantLink> links,
        String tool,
        boolean aiUsed) {
}
