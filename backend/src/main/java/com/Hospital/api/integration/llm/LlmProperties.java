package com.Hospital.api.integration.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("assistant.llm")
public record LlmProperties(String provider, String model, String apiKey) {
}
