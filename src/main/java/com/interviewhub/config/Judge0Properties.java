package com.interviewhub.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("app.judge0")
@Validated
public record Judge0Properties(String baseUrl, String apiKey, @Positive int timeoutMs) {}
