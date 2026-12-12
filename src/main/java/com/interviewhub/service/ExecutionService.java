package com.interviewhub.service;

import com.interviewhub.client.Judge0Client;
import com.interviewhub.dto.execution.*;
import com.interviewhub.entity.RoomStatus;
import com.interviewhub.security.UserPrincipal;
import com.interviewhub.websocket.RoomSessionRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
@RequiredArgsConstructor
public class ExecutionService {
    private final Judge0Client judge;
    private final RoomService rooms;
    private final RoomSessionRegistry sessions;

    public RunResponse run(RunRequest request, Long roomId, UserPrincipal user) {
        if (roomId != null && rooms.get(roomId, user).status() == RoomStatus.ENDED) {
            throw new ResponseStatusException(CONFLICT, "Room ended");
        }
        RunResponse result = judge.execute(request);
        if (roomId != null) sessions.shareResult(roomId, user.id(), result);
        return result;
    }
}
