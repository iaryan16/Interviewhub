package com.interviewhub.service;

import com.interviewhub.dto.feedback.FeedbackResponse;
import com.interviewhub.dto.room.*;
import com.interviewhub.entity.*;
import com.interviewhub.repository.*;
import com.interviewhub.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
public class InterviewService {
    private final RoomRepository rooms;
    private final UserRepository users;
    private final FeedbackRepository feedback;

    @Transactional(readOnly = true)
    public List<InterviewResponse> history(UserPrincipal user) {
        var history = rooms.findByInterviewerIdOrCandidateIdOrderByCreatedAtDesc(user.id(), user.id());
        if (history.isEmpty()) return List.of();
        boolean owner = user.role() == Role.INTERVIEWER;
        // Batch lookups avoid two extra queries per row. Never load evaluations for candidates.
        var ids = history.stream().map(r -> owner ? r.getCandidateId() : r.getInterviewerId())
                .filter(Objects::nonNull).distinct().toList();
        var names = users.findAllById(ids).stream().collect(toMap(User::getId, User::getName));
        Map<Long, FeedbackResponse> reviews = owner
                ? feedback.findAllByRoomIdIn(history.stream().map(Room::getId).toList()).stream()
                    .collect(toMap(Feedback::getRoomId, FeedbackResponse::from))
                : Map.of();
        return history.stream().map(room -> new InterviewResponse(RoomResponse.from(room),
                names.get(owner ? room.getCandidateId() : room.getInterviewerId()), reviews.get(room.getId()))).toList();
    }
}
