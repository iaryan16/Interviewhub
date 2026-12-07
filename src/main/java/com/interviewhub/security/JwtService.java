package com.interviewhub.security;

import com.interviewhub.config.JwtProperties;
import com.interviewhub.repository.UserRepository;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
@Slf4j
public class JwtService {
    private final SecretKey key;
    private final JwtParser parser;
    private final long lifetime;
    private final UserRepository users;

    public JwtService(JwtProperties props, Environment environment, UserRepository users) {
        this.users = users;
        this.lifetime = props.expirationMs();
        if (props.secret().isBlank() && environment.acceptsProfiles(Profiles.of("dev & !prod"))) {
            key = Jwts.SIG.HS256.key().build();
            log.info("Using an ephemeral development signing key. Tokens expire on restart.");
        } else {
            byte[] bytes = props.secret().getBytes(StandardCharsets.UTF_8);
            if (props.secret().isBlank() || bytes.length < 32) {
                throw new IllegalStateException("JWT_SECRET must contain at least 32 random bytes");
            }
            key = Keys.hmacShaKeyFor(bytes);
        }
        parser = Jwts.parser().verifyWith(key).requireIssuer("interviewhub").build();
    }

    public String issue(long userId) {
        Instant now = Instant.now();
        return Jwts.builder().issuer("interviewhub").subject(Long.toString(userId))
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusMillis(lifetime)))
                .signWith(key).compact();
    }

    public Optional<UserPrincipal> authenticate(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            if (claims.getExpiration() == null) return Optional.empty();
            return users.findById(Long.parseLong(claims.getSubject())).map(UserPrincipal::from);
        } catch (JwtException | IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }
}
