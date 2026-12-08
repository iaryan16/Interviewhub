package com.interviewhub.dto.auth;

import com.interviewhub.entity.Role;

public record AuthResponse(String token, long id, String name, Role role) {}
