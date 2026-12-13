package com.interviewhub;

import com.interviewhub.dto.feedback.FeedbackRequest;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Role;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;

class HistoryIntegrationTest extends LiveServerTest {
    @Test
    void isolatesHistoryAndPrivateFeedback() {
        var owner = register(Role.INTERVIEWER);
        var guest = register(Role.CANDIDATE);
        var other = register(Role.INTERVIEWER);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        assertThat(call(owner, GET, "/api/interviews", null, String.class).getBody()).contains("CREATED");
        call(guest, POST, "/api/rooms/join/" + room.code(), null, RoomResponse.class);
        String url = "/api/rooms/" + room.id();
        call(owner, POST, url + "/end", null, RoomResponse.class);
        var valid = new FeedbackRequest(4, "Private notes", "Proceed");
        var invalid = new FeedbackRequest(6, "", "Proceed");
        String post = url + "/feedback";
        assertThat(call(guest, POST, post, valid, String.class).getStatusCode().value()).isEqualTo(403);
        assertThat(call(other, POST, post, valid, String.class).getStatusCode().value()).isEqualTo(403);
        assertThat(call(owner, POST, post, invalid, String.class).getStatusCode().value()).isEqualTo(400);
        assertThat(call(owner, POST, post, valid, String.class).getStatusCode().value()).isEqualTo(201);
        assertThat(call(owner, POST, post, valid, String.class).getStatusCode().value()).isEqualTo(409);
        assertThat(call(owner, GET, "/api/interviews", null, String.class).getBody()).contains("Private notes");
        assertThat(call(guest, GET, "/api/interviews", null, String.class).getBody())
                .contains(room.code()).doesNotContain("feedback", "Private notes", "Proceed");
        assertThat(call(other, GET, "/api/interviews", null, String.class).getBody()).isEqualTo("[]");
    }
}
