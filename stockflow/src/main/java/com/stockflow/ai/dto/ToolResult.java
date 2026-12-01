package com.stockflow.ai.dto;

import java.util.List;

public record ToolResult(String summary, List<AssistantLink> links) {
}
