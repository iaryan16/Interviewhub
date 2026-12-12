package com.interviewhub.dto.execution;

import jakarta.validation.constraints.*;

public record RunRequest(@NotBlank @Size(max = 60000) String code, @Positive int languageId,
                         @Size(max = 16000) String stdin) {}
