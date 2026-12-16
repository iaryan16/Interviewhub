package com.interviewhub.service;

import com.interviewhub.dto.admin.RoomDirectoryQuery;
import com.interviewhub.dto.admin.RoomDirectoryResponse;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.Room;
import com.interviewhub.repository.FeedbackRepository;
import com.interviewhub.repository.RoomRepository;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminRoomService {
    private final RoomRepository rooms;
    private final FeedbackRepository feedback;
    private final ApplicationEventPublisher events;

    public record RoomsDeleted(List<Long> ids) {}

    @Transactional(readOnly = true)
    public RoomDirectoryResponse list(RoomDirectoryQuery query) {
        var request = PageRequest.of(query.page(), query.size(), Sort.by("id").descending());
        if (request.getOffset() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(BAD_REQUEST, "Page offset too large");
        }
        Long userId = query.userId();
        var result = userId == null ? rooms.findAll(request)
                : rooms.findByInterviewerIdOrCandidateId(userId, userId, request);
        return new RoomDirectoryResponse(result.map(RoomResponse::from).getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public void delete(long id, UserPrincipal admin) {
        var room = rooms.findForUpdateById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Room not found"));
        remove(List.of(room.getId()));
        log.info("Admin {} requested deletion of room {}", admin.id(), id);
    }

    // Called in the account deletion transaction, after locking the user.
    void deleteForUser(long id, int expectedRooms) {
        var linked = rooms.findByInterviewerIdOrCandidateIdOrderById(id, id);
        if (linked.size() != expectedRooms) {
            throw new ResponseStatusException(CONFLICT, "This account has " + linked.size()
                    + " linked rooms. Review the account again before deleting.");
        }
        if (!linked.isEmpty()) remove(linked.stream().map(Room::getId).toList());
    }

    private void remove(List<Long> ids) {
        // Remove dependents first. The socket listener runs only after both deletes commit.
        feedback.deleteForRooms(ids);
        rooms.deleteAllByIdInBatch(ids);
        events.publishEvent(new RoomsDeleted(ids));
    }
}
