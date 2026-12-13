package com.interviewhub.controller;

import com.interviewhub.dto.feedback.*;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class FeedbackController {
    private final FeedbackService feedback;

    @PostMapping("/api/rooms/{id}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse submit(@PathVariable long id, @Valid @RequestBody FeedbackRequest request,
                                   @AuthenticationPrincipal UserPrincipal user) {
        return feedback.submit(id, request, user);
    }
}
