package com.interviewhub.dto.room;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.interviewhub.dto.feedback.FeedbackResponse;

public record InterviewResponse(RoomResponse room, String participant,
                                @JsonInclude(JsonInclude.Include.NON_NULL) FeedbackResponse feedback) {}
