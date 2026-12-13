package com.interviewhub.service;

import com.interviewhub.dto.feedback.*;
import com.interviewhub.entity.*;
import com.interviewhub.repository.FeedbackRepository;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedbackService {
    private final RoomService rooms;
    private final FeedbackRepository feedback;

    @Transactional
    public FeedbackResponse submit(long id, FeedbackRequest request, UserPrincipal user) {
        var room = rooms.get(id, user);
        if (user.role() != Role.INTERVIEWER || room.interviewerId() != user.id()) {
            throw new ResponseStatusException(FORBIDDEN, "Only the room interviewer can submit feedback");
        }
        if (room.status() != RoomStatus.ENDED) throw new ResponseStatusException(CONFLICT, "End the interview first");
        if (feedback.existsByRoomId(id)) throw new ResponseStatusException(CONFLICT, "Feedback already submitted");
        var saved = feedback.save(new Feedback(id, request.rating(), request.notes().strip(), request.recommendation().strip()));
        log.info("Saved feedback for room {}", id);
        return FeedbackResponse.from(saved);
    }
}
