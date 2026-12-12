package com.interviewhub.controller;

import com.interviewhub.dto.execution.*;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.ExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ExecutionController {
    private final ExecutionService executions;

    @PostMapping("/api/run")
    public RunResponse run(@Valid @RequestBody RunRequest request, @RequestParam(required = false) Long roomId,
                           @AuthenticationPrincipal UserPrincipal user) {
        return executions.run(request, roomId, user);
    }
}
