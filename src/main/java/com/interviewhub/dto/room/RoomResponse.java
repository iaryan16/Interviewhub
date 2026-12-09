package com.interviewhub.dto.room;

import com.interviewhub.entity.Room;
import com.interviewhub.entity.RoomStatus;
import java.time.Instant;

public record RoomResponse(long id, String code, long interviewerId, Long candidateId,
                           RoomStatus status, Instant createdAt, Instant endedAt) {
    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getCode(), room.getInterviewerId(),
                room.getCandidateId(), room.getStatus(), room.getCreatedAt(), room.getEndedAt());
    }
}
