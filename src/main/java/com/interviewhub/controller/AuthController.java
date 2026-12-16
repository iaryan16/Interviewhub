package com.interviewhub.controller;

import com.interviewhub.dto.auth.*;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal UserPrincipal user) {
        return new AccountResponse(user.id(), user.name(), user.role(), user.admin());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }
}
