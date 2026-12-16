package com.interviewhub.service;

import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.*;
import com.interviewhub.repository.RoomRepository;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();
    private final RoomRepository rooms;
    private final org.springframework.context.ApplicationEventPublisher events;

    public record RoomEnded(long id) {}

    public RoomResponse create(UserPrincipal user) {
        requireRole(user, Role.INTERVIEWER);
        String code;
        do {
            var buffer = new StringBuilder();
            for (int i = 0; i < 8; i++) buffer.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            code = buffer.toString();
        } while (rooms.existsByCode(code));
        Room room = rooms.save(new Room(code, user.id()));
        log.info("Created room {} for interviewer {}", room.getId(), user.id());
        return RoomResponse.from(room);
    }

    @Transactional
    public RoomResponse join(String code, UserPrincipal user) {
        requireRole(user, Role.CANDIDATE);
        // Hold the row lock through the status check and write, including against concurrent end().
        Room room = rooms.findByCode(code.strip().toUpperCase(Locale.ROOT)).orElseThrow(this::missing);
        if (room.getStatus() == RoomStatus.ENDED) throw new ResponseStatusException(CONFLICT, "Room ended");
        if (room.getCandidateId() != null) {
            if (room.getCandidateId().equals(user.id())) return RoomResponse.from(room);
            throw new ResponseStatusException(CONFLICT, "Room already occupied");
        }
        room.admit(user.id());
        log.info("Candidate {} joined room {}", user.id(), room.getId());
        return RoomResponse.from(room);
    }

    public RoomResponse get(long id, UserPrincipal user) {
        Room room = rooms.findById(id).orElseThrow(this::missing);
        if (!room.contains(user.id())) throw new ResponseStatusException(FORBIDDEN, "Room members only");
        return RoomResponse.from(room);
    }

    public boolean canConnect(long id, UserPrincipal user) {
        return rooms.findById(id)
                .filter(room -> room.contains(user.id()) && room.getStatus() != RoomStatus.ENDED)
                .isPresent();
    }

    @Transactional
    public RoomResponse end(long id, UserPrincipal user) {
        requireRole(user, Role.INTERVIEWER);
        Room room = rooms.findForUpdateById(id).orElseThrow(this::missing);
        if (!room.getInterviewerId().equals(user.id())) {
            throw new ResponseStatusException(FORBIDDEN, "Only the room owner can end the interview");
        }
        if (room.getStatus() != RoomStatus.ENDED) {
            room.end();
            events.publishEvent(new RoomEnded(id));
            log.info("Ended room {}", id);
        }
        return RoomResponse.from(room);
    }

    private void requireRole(UserPrincipal user, Role role) {
        if (user.role() != role) throw new ResponseStatusException(FORBIDDEN, "Requires role " + role);
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Room not found");
    }
}
