package com.interviewhub.dto.feedback;

import com.interviewhub.entity.Feedback;
import java.time.Instant;

public record FeedbackResponse(long id, long roomId, int rating, String notes,
                               String recommendation, Instant createdAt) {
    public static FeedbackResponse from(Feedback feedback) {
        return new FeedbackResponse(feedback.getId(), feedback.getRoomId(), feedback.getRating(),
                feedback.getNotes(), feedback.getRecommendation(), feedback.getCreatedAt());
    }
}
