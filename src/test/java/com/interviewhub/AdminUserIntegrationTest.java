package com.interviewhub;

import com.fasterxml.jackson.databind.JsonNode;
import com.interviewhub.dto.auth.AuthResponse;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class AdminUserIntegrationTest extends LiveServerTest {
    private static final String DIRECTORY = "/api/admin/users";
    @Autowired JdbcTemplate db;

    @Test
    void requiresAnExplicitGrantEvenIfSignupRequestsAdminAccess() {
        assertThat(http.getForEntity(DIRECTORY, String.class).getStatusCode().value()).isEqualTo(401);
        var signup = Map.of("email", UUID.randomUUID() + "@test.org", "name", "Applicant",
                "password", UUID.randomUUID().toString(), "role", "ADMIN");
        assertThat(http.postForEntity("/api/auth/register", signup, String.class)
                .getStatusCode().value()).isEqualTo(400);

        for (var role : Role.values()) {
            var request = Map.of("email", UUID.randomUUID() + "@test.org", "name", "Tester",
                    "password", UUID.randomUUID().toString(), "role", role, "admin", true);
            var account = http.postForObject("/api/auth/register", request, AuthResponse.class);
            var denied = call(account, GET, DIRECTORY, null, JsonNode.class);
            assertThat(denied.getStatusCode().value()).isEqualTo(403);
            assertThat(denied.getBody().path("status").asInt()).isEqualTo(403);
        }
    }

    @Test
    void listsOnlyDirectoryFieldsAndChecksTheGrantAgainOnEveryRequest() {
        var admin = register(Role.INTERVIEWER);
        var candidate = register(Role.CANDIDATE);
        assertThat(http.getForEntity("/api/auth/me", String.class).getStatusCode().value()).isEqualTo(401);
        assertAdminStatus(admin, false);
        setAdmin(admin, true);
        assertAdminStatus(admin, true);
        var result = call(admin, GET, DIRECTORY, null, JsonNode.class);
        assertThat(result.getStatusCode().value()).isEqualTo(200);
        var body = result.getBody();
        assertThat(body.get("page").asInt()).isZero();
        assertThat(body.get("size").asInt()).isEqualTo(25);
        assertThat(body.get("totalElements").asLong()).isEqualTo(db.queryForObject(
                "select count(*) from users", Long.class));
        assertThat(body.get("users")).isNotEmpty().allSatisfy(row ->
                assertThat(row.fieldNames()).toIterable().containsExactlyInAnyOrder("id", "name", "email", "role"));

        for (var participant : new AuthResponse[]{admin, candidate}) {
            var count = db.queryForObject("select count(*) from users where role = ?",
                    Integer.class, participant.role().name());
            // The accounts just created have the highest ID of their respective roles.
            var path = DIRECTORY + "?role=" + participant.role() + "&size=1&page=" + (count - 1);
            var page = call(admin, GET, path, null, JsonNode.class).getBody();
            assertThat(page.get("totalElements").asInt()).isEqualTo(count);
            assertThat(page.get("totalPages").asInt()).isEqualTo(count);
            assertThat(page.get("users").size()).isOne();
            var user = page.get("users").get(0);
            assertThat(user.get("id").asLong()).isEqualTo(participant.id());
            assertThat(user.get("role").asText()).isEqualTo(participant.role().name());
            assertThat(user.get("name").asText()).isEqualTo(participant.name());
            assertThat(user.get("email").asText()).endsWith("@test.org");
        }

        setAdmin(admin, false);
        assertAdminStatus(admin, false);
        assertThat(call(admin, GET, DIRECTORY, null, String.class).getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void directoryAccessDoesNotGrantRoomPrivileges() {
        var owner = register(Role.INTERVIEWER);
        var admin = register(Role.CANDIDATE);
        setAdmin(admin, true);
        var room = call(owner, POST, "/api/rooms", null, RoomResponse.class).getBody();
        assertThat(call(admin, GET, DIRECTORY, null, String.class).getStatusCode().value()).isEqualTo(200);
        assertThat(call(admin, GET, "/api/rooms/" + room.id(), null, String.class)
                .getStatusCode().value()).isEqualTo(403);
        assertThat(call(admin, POST, "/api/rooms", null, String.class).getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void rejectsInvalidFiltersAndPagination() {
        var admin = register(Role.CANDIDATE);
        setAdmin(admin, true);
        for (String query : new String[]{"role=ADMIN", "page=-1", "size=0", "size=101",
                "size=invalid", "page=2147483647&size=100"}) {
            assertThat(call(admin, GET, DIRECTORY + "?" + query, null, String.class)
                    .getStatusCode().value()).as(query).isEqualTo(400);
        }
    }

    private void assertAdminStatus(AuthResponse account, boolean granted) {
        var profile = call(account, GET, "/api/auth/me", null, JsonNode.class).getBody();
        assertThat(profile.fieldNames()).toIterable().containsExactlyInAnyOrder("id", "name", "role", "admin");
        assertThat(profile.get("id").asLong()).isEqualTo(account.id());
        assertThat(profile.get("admin").booleanValue()).isEqualTo(granted);
    }

    private void setAdmin(AuthResponse account, boolean granted) {
        assertThat(db.update("update users set is_admin = ? where id = ?", granted, account.id())).isOne();
    }
}
