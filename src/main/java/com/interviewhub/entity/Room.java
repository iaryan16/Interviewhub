package com.interviewhub.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "rooms")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Room {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private Long interviewerId;
    private Long candidateId;
    @Enumerated(EnumType.STRING)
    private RoomStatus status;
    private Instant createdAt;
    private Instant endedAt;

    public Room(String code, long interviewerId) {
        this.code = code;
        this.interviewerId = interviewerId;
        this.status = RoomStatus.CREATED;
        this.createdAt = Instant.now();
    }

    public void admit(long candidateId) {
        this.candidateId = candidateId;
        this.status = RoomStatus.ACTIVE;
    }

    public void end() {
        this.status = RoomStatus.ENDED;
        this.endedAt = Instant.now();
    }

    public boolean contains(long userId) {
        return interviewerId.equals(userId) || Long.valueOf(userId).equals(candidateId);
    }
}
