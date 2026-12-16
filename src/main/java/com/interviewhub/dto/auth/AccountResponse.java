package com.interviewhub.dto.auth;

import com.interviewhub.entity.Role;

public record AccountResponse(long id, String name, Role role, boolean admin) {}
