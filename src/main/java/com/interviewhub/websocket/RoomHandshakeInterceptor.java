package com.interviewhub.websocket;

import com.interviewhub.entity.RoomStatus;
import com.interviewhub.security.JwtService;
import com.interviewhub.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class RoomHandshakeInterceptor implements HandshakeInterceptor {
    private final JwtService jwt;
    private final RoomService rooms;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler handler, Map<String, Object> attributes) {
        // Browser WebSocket cannot set an Authorization header. Never log the query string.
        var http = ((ServletServerHttpRequest) request).getServletRequest();
        var user = jwt.authenticate(http.getParameter("token"));
        if (user.isEmpty()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        try {
            long id = Long.parseLong(http.getParameter("roomId"));
            if (rooms.get(id, user.get()).status() == RoomStatus.ENDED) {
                response.setStatusCode(HttpStatus.CONFLICT);
                return false;
            }
            // Pin identity to the upgraded connection so a frame cannot select another room.
            attributes.put("roomId", id);
            attributes.put("user", user.get());
            return true;
        } catch (NumberFormatException e) {
            response.setStatusCode(HttpStatus.BAD_REQUEST);
        } catch (ResponseStatusException e) {
            response.setStatusCode(e.getStatusCode());
        }
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler handler, Exception exception) {}
}
