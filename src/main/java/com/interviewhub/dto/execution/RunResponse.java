package com.interviewhub.dto.execution;

public record RunResponse(String stdout, String stderr, String compileOutput, String time, String status) {}
