package com.interviewhub;

import com.interviewhub.config.JwtProperties;
import com.interviewhub.dto.auth.*;
import com.interviewhub.entity.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;

class AuthIntegrationTest extends LiveServerTest {
    @Autowired JwtProperties props;

    @Test
    void registerLoginAndVerifyBearerAtHttpBoundary() {
        var account = new RegisterRequest("Sam", "sam@example.org", "test input", Role.CANDIDATE);
        var created = http.postForEntity("/api/auth/register", account, String.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).doesNotContain("password", "test input");
        assertThat(http.postForEntity("/api/auth/register", account, String.class).getStatusCode().value()).isEqualTo(409);
        assertThat(http.postForEntity("/api/auth/login", new LoginRequest(account.email(), "bad"), String.class)
                .getStatusCode().value()).isEqualTo(401);
        var login = http.postForObject("/api/auth/login", new LoginRequest(account.email(), account.password()), AuthResponse.class);
        assertThat(call(login, GET, "/api/no-such-route", null, String.class).getStatusCode().value()).isEqualTo(404);
        String expired = Jwts.builder().issuer("interviewhub").subject(Long.toString(login.id()))
                .expiration(new Date(0)).signWith(Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8))).compact();
        for (String token : new String[]{"invalid", expired}) {
            var bad = new AuthResponse(token, login.id(), login.name(), login.role());
            assertThat(call(bad, GET, "/api/no-such-route", null, String.class).getStatusCode().value()).isEqualTo(401);
        }
    }
}
