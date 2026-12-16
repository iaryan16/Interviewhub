package com.interviewhub.repository;

import com.interviewhub.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    boolean existsByRoomId(long roomId);
    List<Feedback> findAllByRoomIdIn(List<Long> roomIds);

    @Modifying
    @Query("delete from Feedback f where f.roomId in :ids")
    void deleteForRooms(List<Long> ids);
}
