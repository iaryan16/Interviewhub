package com.interviewhub.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "feedback")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Feedback {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long roomId;
    private int rating;
    private String notes;
    private String recommendation;
    private Instant createdAt;

    public Feedback(long roomId, int rating, String notes, String recommendation) {
        this.roomId = roomId;
        this.rating = rating;
        this.notes = notes;
        this.recommendation = recommendation;
        this.createdAt = Instant.now();
    }
}
