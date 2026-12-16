package com.interviewhub.dto.admin;

import com.interviewhub.entity.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UserDirectoryQuery(Role role, @Min(0) Integer page, @Min(1) @Max(100) Integer size) {
    public UserDirectoryQuery {
        if (page == null) page = 0;
        if (size == null) size = 25;
    }
}
