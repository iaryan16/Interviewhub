package com.interviewhub.repository;

import com.interviewhub.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByCode(String code);
    List<Room> findByInterviewerIdOrCandidateIdOrderByCreatedAtDesc(long interviewerId, long candidateId);
    Page<Room> findByInterviewerIdOrCandidateId(long interviewerId, long candidateId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Room> findByInterviewerIdOrCandidateIdOrderById(long interviewerId, long candidateId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Room> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Room> findForUpdateById(long id);
}
