package com.interviewhub;

import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Role;
import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;

class RoomIntegrationTest extends LiveServerTest {
    @Test
    void exactlyOneJoinWins() throws Exception {
        var owner = register(Role.INTERVIEWER);
        var one = register(Role.CANDIDATE);
        var two = register(Role.CANDIDATE);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        assertThat(room.code()).matches("[A-Z2-9]{8}");
        var url = "/api/rooms/" + room.id();
        var join = "/api/rooms/join/" + room.code();
        assertThat(call(one, GET, url, null, String.class).getStatusCode().value()).isEqualTo(403);
        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = pool.submit(() -> { gate.await(); return call(one, POST, join, null, String.class); });
            var b = pool.submit(() -> { gate.await(); return call(two, POST, join, null, String.class); });
            assertThat(new int[]{a.get().getStatusCode().value(), b.get().getStatusCode().value()})
                    .containsExactlyInAnyOrder(200, 409);
        }
        assertThat(call(owner, POST, url + "/end", null, RoomResponse.class).getBody().endedAt()).isNotNull();
        assertThat(call(one, POST, join, null, String.class).getStatusCode().value()).isEqualTo(409);
    }
}
