package com.interviewhub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.webrtc")
public record WebRtcProperties(String stunUrl, String turnUrl, String turnUsername, String turnCredential) {}
