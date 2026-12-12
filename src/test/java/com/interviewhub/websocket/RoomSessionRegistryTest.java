package com.interviewhub.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewhub.dto.execution.RunResponse;
import com.interviewhub.entity.Role;
import com.interviewhub.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.*;
import java.util.Map;
import static org.mockito.Mockito.*;

class RoomSessionRegistryTest {
    private WebSocketSession socket(long user) {
        var socket = mock(WebSocketSession.class);
        when(socket.getAttributes()).thenReturn(Map.of("roomId", 9L, "user",
                new UserPrincipal(user, "Test", user == 1 ? Role.INTERVIEWER : Role.CANDIDATE)));
        when(socket.isOpen()).thenReturn(true);
        return socket;
    }

    @Test
    void resultReachesOnlyTheOtherMember() throws Exception {
        var registry = new RoomSessionRegistry(new ObjectMapper());
        var a = socket(1);
        var b = socket(2);
        registry.connect(a, () -> true);
        registry.connect(b, () -> true);
        clearInvocations(a, b);
        registry.shareResult(9, 1, new RunResponse("hello", null, null, "0.1", "Accepted"));
        verify(b).sendMessage(argThat(m -> m.getPayload().toString().contains("\"stdout\":\"hello\"")));
        verify(a, never()).sendMessage(any());
    }
}
