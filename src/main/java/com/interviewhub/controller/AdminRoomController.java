package com.interviewhub.controller;

import com.interviewhub.dto.admin.RoomDirectoryQuery;
import com.interviewhub.dto.admin.RoomDirectoryResponse;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.AdminRoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
public class AdminRoomController {
    private final AdminRoomService rooms;

    @GetMapping
    public RoomDirectoryResponse list(@Valid @ModelAttribute RoomDirectoryQuery query) {
        return rooms.list(query);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, @AuthenticationPrincipal UserPrincipal admin) {
        rooms.delete(id, admin);
    }
}
