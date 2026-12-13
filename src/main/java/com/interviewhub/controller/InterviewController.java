package com.interviewhub.controller;

import com.interviewhub.dto.room.InterviewResponse;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class InterviewController {
    private final InterviewService interviews;

    @GetMapping("/api/interviews")
    public List<InterviewResponse> history(@AuthenticationPrincipal UserPrincipal user) {
        return interviews.history(user);
    }
}
