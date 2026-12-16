package com.interviewhub.repository;

import com.interviewhub.dto.admin.UserSummary;
import com.interviewhub.entity.Role;
import com.interviewhub.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<User> findByIdInOrderById(List<Long> ids);

    // Project only directory fields so password hashes stay out of these queries.
    Page<UserSummary> findAllProjectedBy(Pageable pageable);
    Page<UserSummary> findByRole(Role role, Pageable pageable);
}
