package com.interviewhub;

import com.interviewhub.dto.auth.*;
import com.interviewhub.entity.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class LiveServerTest {
    @Autowired protected TestRestTemplate http;
    @Autowired protected JdbcTemplate db;
    @LocalServerPort protected int port;

    protected AuthResponse register(Role role) {
        return http.postForObject("/api/auth/register", new RegisterRequest("Tester",
                UUID.randomUUID() + "@test.org", UUID.randomUUID().toString(), role), AuthResponse.class);
    }

    protected AuthResponse registerAdmin() {
        var admin = register(Role.INTERVIEWER);
        db.update("update users set is_admin = true where id = ?", admin.id());
        return admin;
    }

    protected <T> ResponseEntity<T> call(AuthResponse user, HttpMethod method, String path, Object body, Class<T> type) {
        var headers = new HttpHeaders();
        headers.setBearerAuth(user.token());
        return http.exchange(path, method, new HttpEntity<>(body, headers), type);
    }
}
