package com.interviewhub.service;

import com.interviewhub.dto.auth.*;
import com.interviewhub.entity.User;
import com.interviewhub.repository.UserRepository;
import com.interviewhub.security.JwtService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

@Service
@Slf4j
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtService jwt) {
        this.users = users;
        this.passwords = passwords;
        this.jwt = jwt;
        // Pay the same BCrypt cost for an unknown email as for a wrong password.
        this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }

    public AuthResponse register(RegisterRequest request) {
        checkLength(request.password());
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Email already registered");
        }
        User user = users.save(new User(request.name().strip(), email,
                passwords.encode(request.password()), request.role()));
        log.info("Registered {} account {}", user.getRole(), user.getId());
        return authenticated(user);
    }

    public AuthResponse login(LoginRequest request) {
        checkLength(request.password());
        var user = users.findByEmail(request.email().strip().toLowerCase(Locale.ROOT));
        if (!passwords.matches(request.password(), user.map(User::getPasswordHash).orElse(dummyHash))
                || user.isEmpty()) {
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid email or password");
        }
        return authenticated(user.get());
    }

    private void checkLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(BAD_REQUEST, "Password exceeds BCrypt's 72-byte limit");
        }
    }

    private AuthResponse authenticated(User user) {
        return new AuthResponse(jwt.issue(user.getId()), user.getId(), user.getName(), user.getRole());
    }
}
