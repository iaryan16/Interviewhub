package com.interviewhub.dto.feedback;

import jakarta.validation.constraints.*;

public record FeedbackRequest(@Min(1) @Max(5) int rating, @NotNull @Size(max = 4000) String notes,
                              @NotBlank @Size(max = 100) String recommendation) {}
