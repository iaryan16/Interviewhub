package com.interviewhub.controller;

import com.interviewhub.dto.admin.UserDirectoryQuery;
import com.interviewhub.dto.admin.UserDirectoryResponse;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdminUserController {
    private final AdminUserService users;

    @GetMapping("/api/admin/users")
    public UserDirectoryResponse list(@Valid @ModelAttribute UserDirectoryQuery query) {
        return users.list(query);
    }

    @DeleteMapping("/api/admin/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, @RequestParam(defaultValue = "0") int expectedRooms,
                       @AuthenticationPrincipal UserPrincipal admin) {
        users.delete(id, expectedRooms, admin);
    }
}
