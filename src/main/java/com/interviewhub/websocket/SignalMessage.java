package com.interviewhub.websocket;

import com.fasterxml.jackson.databind.JsonNode;

public record SignalMessage(String type, JsonNode data) {}
