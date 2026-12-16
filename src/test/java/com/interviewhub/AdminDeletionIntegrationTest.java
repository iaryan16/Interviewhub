package com.interviewhub;

import com.interviewhub.dto.admin.RoomDirectoryResponse;
import com.interviewhub.dto.auth.AuthResponse;
import com.interviewhub.dto.feedback.FeedbackRequest;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Role;
import com.interviewhub.repository.FeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;

class AdminDeletionIntegrationTest extends LiveServerTest {
    @Autowired FeedbackRepository feedback;

    @Test
    void blocksAnonymousAndNonAdminsAndPreventsSelfDeletion() {
        var admin = registerAdmin();
        var owner = register(Role.INTERVIEWER);
        var guest = register(Role.CANDIDATE);
        var room = create(owner);
        for (String path : new String[]{"/api/admin/users/" + guest.id(), "/api/admin/rooms/" + room.id()}) {
            assertThat(http.exchange(path, DELETE, null, String.class).getStatusCode().value()).isEqualTo(401);
            assertThat(delete(owner, path)).isEqualTo(403);
            assertThat(delete(guest, path)).isEqualTo(403);
        }
        assertThat(call(owner, GET, "/api/admin/rooms", null, String.class).getStatusCode().value()).isEqualTo(403);
        assertThat(delete(admin, "/api/admin/users/" + admin.id())).isEqualTo(409);
        assertThat(delete(admin, "/api/admin/users/" + guest.id())).isEqualTo(204);
        assertThat(delete(admin, "/api/admin/users/" + guest.id())).isEqualTo(404);
        assertThat(call(guest, GET, "/api/auth/me", null, String.class).getStatusCode().value()).isEqualTo(401);
        assertThat(delete(admin, "/api/admin/rooms/" + room.id())).isEqualTo(204);
        assertThat(delete(admin, "/api/admin/rooms/" + room.id())).isEqualTo(404);
    }

    @Test
    void deletesOnlyTheSelectedRoomAndItsFeedback() {
        var admin = registerAdmin();
        var owner = register(Role.INTERVIEWER);
        var room = reviewed(owner, register(Role.CANDIDATE));
        var untouched = create(owner);
        var result = call(admin, GET, "/api/admin/rooms?userId=" + owner.id() + "&size=1",
                null, RoomDirectoryResponse.class).getBody();
        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.rooms()).extracting(RoomResponse::id).containsExactly(untouched.id());
        assertThat(call(admin, GET, "/api/admin/rooms", null, String.class).getBody())
                .contains(room.code()).doesNotContain("Confidential", "recommendation");
        assertThat(delete(admin, "/api/admin/rooms/" + room.id())).isEqualTo(204);
        assertThat(feedback.existsByRoomId(room.id())).isFalse();
        assertThat(call(owner, GET, "/api/interviews", null, String.class).getBody())
                .contains(untouched.code()).doesNotContain(room.code());
    }

    @Test
    void requiresTheConfirmedRoomCountForBothParticipantRoles() {
        var admin = registerAdmin();
        var owner = register(Role.INTERVIEWER);
        var guest = register(Role.CANDIDATE);
        var room = reviewed(owner, guest);
        var path = "/api/admin/users/" + owner.id();
        assertThat(delete(admin, path)).isEqualTo(409);
        var other = create(owner);
        assertThat(delete(admin, path + "?expectedRooms=1")).isEqualTo(409);
        assertThat(feedback.existsByRoomId(room.id())).isTrue();
        assertThat(delete(admin, "/api/admin/users/" + guest.id() + "?expectedRooms=1")).isEqualTo(204);
        assertThat(feedback.existsByRoomId(room.id())).isFalse();
        assertThat(call(owner, GET, "/api/interviews", null, String.class).getBody()).contains(other.code());
        create(owner);
        assertThat(delete(admin, path + "?expectedRooms=2")).isEqualTo(204);
        assertThat(call(owner, GET, "/api/auth/me", null, String.class).getStatusCode().value()).isEqualTo(401);
        assertThat(call(admin, GET, "/api/admin/rooms?userId=" + owner.id(), null, RoomDirectoryResponse.class)
                .getBody().rooms()).isEmpty();
    }

    private RoomResponse create(AuthResponse owner) {
        return call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
    }

    private RoomResponse reviewed(AuthResponse owner, AuthResponse guest) {
        var room = create(owner);
        call(guest, POST, "/api/rooms/join/" + room.code(), null, RoomResponse.class);
        var path = "/api/rooms/" + room.id();
        call(owner, POST, path + "/end", null, RoomResponse.class);
        assertThat(call(owner, POST, path + "/feedback", new FeedbackRequest(4, "Confidential", "Hire"),
                String.class).getStatusCode().value()).isEqualTo(201);
        return room;
    }

    private int delete(AuthResponse admin, String path) {
        return call(admin, DELETE, path, null, String.class).getStatusCode().value();
    }
}
