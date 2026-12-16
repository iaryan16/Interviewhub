package com.interviewhub.controller;

import com.interviewhub.dto.admin.UserDirectoryQuery;
import com.interviewhub.dto.admin.UserDirectoryResponse;
import com.interviewhub.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminUserController {
    private final AdminUserService users;

    @GetMapping("/api/admin/users")
    public UserDirectoryResponse list(@Valid @ModelAttribute UserDirectoryQuery query) {
        return users.list(query);
    }
}
