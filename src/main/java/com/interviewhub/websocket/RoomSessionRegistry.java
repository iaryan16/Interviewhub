package com.interviewhub.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewhub.dto.execution.RunResponse;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import com.interviewhub.service.RoomService.RoomEnded;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

@Component
@Slf4j
@RequiredArgsConstructor
public class RoomSessionRegistry {
    private final ObjectMapper mapper;

    public void shareResult(long id, long author, RunResponse result) {
        var members = sessions.get(id);
        if (members == null) return;
        try {
            var message = new SignalMessage("code", mapper.valueToTree(Map.of("result", result)));
            var frame = new TextMessage(mapper.writeValueAsString(message));
            members.forEach(s -> {
                if (user(s).id() != author) send(s, frame);
            });
        } catch (JsonProcessingException ex) {
            log.warn("Could not share result in room {}", id);
        }
    }
    private final ConcurrentHashMap<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    static long roomId(WebSocketSession session) {
        return (long) session.getAttributes().get("roomId");
    }

    static UserPrincipal user(WebSocketSession session) {
        return (UserPrincipal) session.getAttributes().get("user");
    }

    public void connect(WebSocketSession session, BooleanSupplier active) {
        long id = roomId(session);
        // A map alone cannot make "check capacity, insert, choose offerer" one operation.
        // compute serializes membership changes for the key. Send only after leaving it.
        var peers = new ArrayList<WebSocketSession>(1);
        var rejection = new ArrayList<CloseStatus>(1);
        sessions.compute(id, (key, members) -> {
            if (!active.getAsBoolean()) {
                rejection.add(new CloseStatus(4000, "Room ended"));
                return members;
            }
            if (members == null) members = ConcurrentHashMap.newKeySet();
            if (members.size() >= 2 || members.stream().anyMatch(s -> user(s).id() == user(session).id())) {
                rejection.add(new CloseStatus(4001, "Already connected"));
                return members;
            }
            peers.addAll(members);
            members.add(session);
            return members;
        });
        if (!rejection.isEmpty()) {
            close(session, rejection.getFirst());
            return;
        }
        log.info("User {} connected to room {}", user(session).id(), id);
        peers.forEach(peer -> send(peer, new TextMessage("{\"type\":\"ready\"}")));
    }

    public void disconnect(WebSocketSession session) {
        long id = roomId(session);
        var remaining = new ArrayList<WebSocketSession>(1);
        sessions.computeIfPresent(id, (key, members) -> {
            if (members.remove(session)) remaining.addAll(members);
            return members.isEmpty() ? null : members;
        });
        remaining.forEach(peer -> send(peer, new TextMessage("{\"type\":\"peer-left\"}")));
        log.info("User {} disconnected from room {}", user(session).id(), id);
    }

    public void relay(WebSocketSession sender, TextMessage message) {
        var members = sessions.get(roomId(sender));
        if (members == null || !members.contains(sender)) return;
        for (var peer : members) {
            if (peer != sender) send(peer, message);
        }
    }

    // An end that rolled back must never evict the participants.
    @TransactionalEventListener
    public void ended(RoomEnded event) {
        var members = sessions.remove(event.id());
        if (members != null) members.forEach(s -> close(s, new CloseStatus(4000, "Room ended")));
    }

    private void send(WebSocketSession session, TextMessage message) {
        try {
            // A chat frame and a signaling callback can target the same non-thread-safe socket.
            synchronized (session) {
                if (session.isOpen()) session.sendMessage(message);
            }
        } catch (IOException | IllegalStateException error) {
            log.warn("Send failed in room {}", roomId(session));
            close(session, CloseStatus.SERVER_ERROR);
        }
    }

    private void close(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (IOException error) {
            log.warn("Close failed in room {}", roomId(session));
        }
    }
}
