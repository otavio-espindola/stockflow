package com.stockflow.ai;

public interface AiClient {

    boolean available();

    String chat(String systemPrompt, String userPrompt);
}
