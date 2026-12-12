package com.interviewhub.dto.execution;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Judge0Response(String token, String stdout, String stderr,
                             @JsonProperty("compile_output") String compileOutput,
                             String message, String time, Status status) {
    public record Status(int id, String description) {}
}
