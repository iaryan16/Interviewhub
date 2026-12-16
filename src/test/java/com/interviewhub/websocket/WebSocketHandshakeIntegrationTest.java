package com.interviewhub.websocket;

import com.interviewhub.LiveServerTest;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Role;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.DELETE;

class WebSocketHandshakeIntegrationTest extends LiveServerTest {
    private final HttpClient client = HttpClient.newHttpClient();

    private WebSocket connect(long id, String token, Inbox inbox) throws Exception {
        URI uri = URI.create("ws://localhost:" + port + "/ws/room?roomId=" + id + "&token=" + token);
        return client.newWebSocketBuilder().buildAsync(uri, inbox).get(5, TimeUnit.SECONDS);
    }

    private void rejected(long id, String token, int expected) {
        var error = catchThrowableOfType(ExecutionException.class, () -> connect(id, token, new Inbox()));
        assertThat(error.getCause()).isInstanceOf(WebSocketHandshakeException.class);
        assertThat(((WebSocketHandshakeException) error.getCause()).getResponse().statusCode()).isEqualTo(expected);
    }

    @Test
    void rejectsUninvitedUserInvalidTokenAndEndedRoom() {
        var owner = register(Role.INTERVIEWER);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        rejected(room.id(), register(Role.CANDIDATE).token(), 403);
        rejected(room.id(), "bad", 401);
        call(owner, POST, "/api/rooms/" + room.id() + "/end", null, RoomResponse.class);
        rejected(room.id(), owner.token(), 409);
    }

    @Test
    void deletingAnActiveRoomDisconnectsBothPeersAndRejectsReconnection() throws Exception {
        var admin = registerAdmin();
        var owner = register(Role.INTERVIEWER);
        var guest = register(Role.CANDIDATE);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        call(guest, POST, "/api/rooms/join/" + room.code(), null, RoomResponse.class);
        Inbox first = new Inbox(), second = new Inbox();
        connect(room.id(), owner.token(), first);
        connect(room.id(), guest.token(), second);
        assertThat(first.next()).contains("ready");
        assertThat(call(admin, DELETE, "/api/admin/rooms/" + room.id(), null, String.class)
                .getStatusCode().value()).isEqualTo(204);
        assertThat(first.next()).isEqualTo("closed 4002");
        assertThat(second.next()).isEqualTo("closed 4002");
        rejected(room.id(), owner.token(), 404);
    }

    @Test
    void relaysOnlyToPeerAndHandlesReconnectAndEnd() throws Exception {
        var owner = register(Role.INTERVIEWER);
        var candidate = register(Role.CANDIDATE);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        call(candidate, POST, "/api/rooms/join/" + room.code(), null, RoomResponse.class);
        Inbox first = new Inbox(), second = new Inbox(), duplicate = new Inbox();
        var a = connect(room.id(), owner.token(), first);
        connect(room.id(), owner.token(), duplicate);
        assertThat(duplicate.next()).isEqualTo("closed 4001");
        var b = connect(room.id(), candidate.token(), second);
        assertThat(first.next()).isEqualTo("{\"type\":\"ready\"}");
        a.sendText("{\"type\":\"ready\",\"data\":{}}", true).join();
        String offer = "{\"type\":\"offer\",\"data\":{\"sdp\":\"example\"}}";
        a.sendText(offer, true).join();
        assertThat(second.next()).isEqualTo(offer);
        for (String type : new String[]{"chat", "lang", "code"}) {
            String payload = "{\"type\":\"" + type + "\",\"data\":{\"message\":\"hello\"}}";
            b.sendText(payload, true).join();
            assertThat(first.next()).isEqualTo(payload);
        }
        b.sendClose(1000, "leaving").join();
        assertThat(first.next()).isEqualTo("{\"type\":\"peer-left\"}");
        Inbox rejoined = new Inbox();
        connect(room.id(), candidate.token(), rejoined);
        assertThat(first.next()).contains("ready");
        call(owner, POST, "/api/rooms/" + room.id() + "/end", null, RoomResponse.class);
        assertThat(first.next()).isEqualTo("closed 4000");
        assertThat(rejoined.next()).isEqualTo("closed 4000");
    }

    static class Inbox implements WebSocket.Listener {
        private final BlockingQueue<String> frames = new LinkedBlockingQueue<>();
        private final StringBuilder text = new StringBuilder();

        public CompletionStage<?> onText(WebSocket ws, CharSequence part, boolean last) {
            text.append(part);
            if (last) {
                frames.add(text.toString());
                text.setLength(0);
            }
            ws.request(1);
            return null;
        }

        public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
            frames.add("closed " + code);
            return null;
        }

        String next() throws InterruptedException {
            return frames.poll(5, TimeUnit.SECONDS);
        }
    }
}
