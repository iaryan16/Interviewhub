package com.interviewhub.controller;

import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService rooms;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@AuthenticationPrincipal UserPrincipal user) {
        return rooms.create(user);
    }

    @PostMapping("/join/{code}")
    public RoomResponse join(@PathVariable String code, @AuthenticationPrincipal UserPrincipal user) {
        return rooms.join(code, user);
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable long id, @AuthenticationPrincipal UserPrincipal user) {
        return rooms.get(id, user);
    }

    @PostMapping("/{id}/end")
    public RoomResponse end(@PathVariable long id, @AuthenticationPrincipal UserPrincipal user) {
        return rooms.end(id, user);
    }
}
