package com.interviewhub.service;

import com.interviewhub.dto.feedback.FeedbackRequest;
import com.interviewhub.dto.room.RoomResponse;
import com.interviewhub.entity.*;
import com.interviewhub.repository.FeedbackRepository;
import com.interviewhub.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeedbackServiceTest {
    @Test
    void requiresEndedRoomAndOwningInterviewer() {
        var rooms = mock(RoomService.class);
        var repository = mock(FeedbackRepository.class);
        var service = new FeedbackService(rooms, repository);
        var request = new FeedbackRequest(5, "", "Proceed");
        when(rooms.get(eq(1L), any())).thenReturn(new RoomResponse(1, "ABC", 2, 3L, RoomStatus.ACTIVE, null, null));
        assertThatThrownBy(() -> service.submit(1, request, new UserPrincipal(4, "A", Role.INTERVIEWER)))
                .hasMessageContaining("403");
        assertThatThrownBy(() -> service.submit(1, request, new UserPrincipal(2, "B", Role.INTERVIEWER)))
                .hasMessageContaining("409");
        verifyNoInteractions(repository);
    }
}
