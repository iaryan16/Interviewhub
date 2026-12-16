package com.interviewhub.dto.admin;

import com.interviewhub.dto.room.RoomResponse;
import java.util.List;

public record RoomDirectoryResponse(List<RoomResponse> rooms, int page, int size,
                                    long totalElements, int totalPages) {}
