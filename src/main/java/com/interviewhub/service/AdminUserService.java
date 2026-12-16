package com.interviewhub.service;

import com.interviewhub.dto.admin.UserDirectoryQuery;
import com.interviewhub.dto.admin.UserDirectoryResponse;
import com.interviewhub.repository.UserRepository;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserService {
    private final UserRepository users;
    private final AdminRoomService rooms;

    @Transactional(readOnly = true)
    public UserDirectoryResponse list(UserDirectoryQuery query) {
        var request = PageRequest.of(query.page(), query.size(), Sort.by("id"));
        // JPA accepts only a signed 32-bit offset, even though PageRequest uses a long.
        if (request.getOffset() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page offset too large");
        }
        var result = query.role() == null
                ? users.findAllProjectedBy(request)
                : users.findByRole(query.role(), request);
        return new UserDirectoryResponse(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public void delete(long id, int expectedRooms, UserPrincipal admin) {
        if (admin.id() == id) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own account");
        }
        if (expectedRooms < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room count cannot be negative");
        }
        // Lock both accounts in ID order so two admins cannot simultaneously delete each other.
        var accounts = users.findByIdInOrderById(List.of(admin.id(), id));
        if (accounts.stream().noneMatch(u -> u.getId() == admin.id() && u.isAdmin())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        var target = accounts.stream().filter(u -> u.getId() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        rooms.deleteForUser(id, expectedRooms);
        users.delete(target);
        log.info("Admin {} requested deletion of user {} and {} rooms", admin.id(), id, expectedRooms);
    }
}
