package com.interviewhub.service;

import com.interviewhub.dto.auth.*;
import com.interviewhub.entity.*;
import com.interviewhub.repository.UserRepository;
import com.interviewhub.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService auth = new AuthService(users, encoder, jwt);
    private final RegisterRequest request = new RegisterRequest("Aditi", "A@EXAMPLE.org", "sample input", Role.INTERVIEWER);

    @Test
    void registrationHashesAndNormalizesThenLoginReturnsToken() {
        when(users.save(any())).thenAnswer(call -> {
            User user = call.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 4L);
            assertThat(user.getEmail()).isEqualTo("a@example.org");
            assertThat(encoder.matches(request.password(), user.getPasswordHash())).isTrue();
            when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
            return user;
        });
        when(jwt.issue(4L)).thenReturn("issued");
        var created = auth.register(request);
        assertThat(created.token()).isEqualTo("issued");
        assertThat(auth.login(new LoginRequest(request.email(), request.password()))).isEqualTo(created);
        assertThatThrownBy(() -> auth.login(new LoginRequest(request.email(), "wrong")))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("401");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(users.findByEmail("a@example.org")).thenReturn(Optional.of(mock(User.class)));
        assertThatThrownBy(() -> auth.register(request)).hasMessageContaining("409");
        verify(users, never()).save(any());
    }

    @Test
    void rejectsUnknownAccountAndMultibytePasswordOverLimit() {
        assertThatThrownBy(() -> auth.login(new LoginRequest("absent@example.org", "wrong")))
                .hasMessageContaining("401");
        assertThatThrownBy(() -> auth.login(new LoginRequest("a@example.org", "€".repeat(25))))
                .hasMessageContaining("400");
    }
}
