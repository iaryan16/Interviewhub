package com.interviewhub.repository;

import com.interviewhub.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    boolean existsByRoomId(long roomId);
    List<Feedback> findAllByRoomIdIn(List<Long> roomIds);
}
