package com.interviewhub.dto.admin;

import com.interviewhub.entity.Role;

public record UserSummary(long id, String name, String email, Role role) {}
