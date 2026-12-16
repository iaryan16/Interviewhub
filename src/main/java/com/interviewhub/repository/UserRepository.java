package com.interviewhub.repository;

import com.interviewhub.dto.admin.UserSummary;
import com.interviewhub.entity.Role;
import com.interviewhub.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    // Project only directory fields so password hashes stay out of these queries.
    Page<UserSummary> findAllProjectedBy(Pageable pageable);
    Page<UserSummary> findByRole(Role role, Pageable pageable);
}
