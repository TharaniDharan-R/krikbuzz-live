package com.krikbuzz.backend.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AiProviderConfig {

    private static final Logger log = LoggerFactory.getLogger(AiProviderConfig.class);

    @Bean
    public AiProvider aiProvider(
            @Value("${app.ai.provider:none}") String provider,
            @Value("${app.ai.gemini-api-key:}") String geminiApiKey,
            @Value("${app.ai.gemini-model:gemini-2.0-flash}") String geminiModel,
            @Value("${app.ai.groq-api-key:}") String groqApiKey,
            @Value("${app.ai.groq-model:llama-3.1-8b-instant}") String groqModel,
            @Value("${app.ai.timeout-ms:3000}") int timeoutMs,
            ObjectMapper objectMapper
    ) {
        String normalized = provider == null ? "none" : provider.trim().toLowerCase();
        if ("gemini".equals(normalized) && !geminiApiKey.isBlank()) {
            log.info("Configured AI provider: Gemini ({})", geminiModel);
            return new GeminiAiProvider(geminiApiKey.trim(), geminiModel.trim(), timeoutMs, objectMapper);
        }
        if ("groq".equals(normalized) && !groqApiKey.isBlank()) {
            log.info("Configured AI provider: Groq ({})", groqModel);
            return new GroqAiProvider(groqApiKey.trim(), groqModel.trim(), timeoutMs, objectMapper);
        }
        log.info("Configured AI provider: local-fallback (set AI_PROVIDER=gemini|groq with API key to enable LLM)");
        return new NoOpAiProvider();
    }
}
