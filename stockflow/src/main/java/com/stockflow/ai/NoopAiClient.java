package com.stockflow.ai;

public final class NoopAiClient implements AiClient {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        throw new AiUnavailableException("Nenhum provedor de IA está configurado.");
    }
}
