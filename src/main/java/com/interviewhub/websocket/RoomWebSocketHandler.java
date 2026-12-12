package com.interviewhub.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewhub.entity.RoomStatus;
import com.interviewhub.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RoomWebSocketHandler extends TextWebSocketHandler {
    private static final Set<String> CLIENT_TYPES = Set.of("offer", "answer", "ice", "chat", "code", "lang");
    private final ObjectMapper mapper;
    private final RoomSessionRegistry registry;
    private final RoomService rooms;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // Room end can commit between the HTTP check and WebSocket registration.
        registry.connect(session, () -> rooms.get(RoomSessionRegistry.roomId(session),
                RoomSessionRegistry.user(session)).status() != RoomStatus.ENDED);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage frame) throws IOException {
        try {
            SignalMessage message = mapper.readValue(frame.getPayload(), SignalMessage.class);
            // Only the server can announce ready or peer-left. Ignore forged lifecycle events.
            if (message != null && message.type() != null && CLIENT_TYPES.contains(message.type())
                    && message.data() != null && !message.data().isNull()
                    && !message.data().has("result")) {
                registry.relay(session, new TextMessage(mapper.writeValueAsString(message)));
            }
        } catch (JsonProcessingException invalid) {
            session.close(CloseStatus.BAD_DATA);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.disconnect(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws IOException {
        session.close(CloseStatus.SERVER_ERROR);
    }
}
