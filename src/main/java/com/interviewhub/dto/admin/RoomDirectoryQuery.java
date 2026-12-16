package com.interviewhub.dto.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RoomDirectoryQuery(@Min(1) Long userId, @Min(0) Integer page,
                                 @Min(1) @Max(100) Integer size) {
    public RoomDirectoryQuery {
        if (page == null) page = 0;
        if (size == null) size = 25;
    }
}
