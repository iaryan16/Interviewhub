package com.interviewhub.service;

import com.interviewhub.entity.*;
import com.interviewhub.repository.RoomRepository;
import com.interviewhub.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoomServiceTest {
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomService service = new RoomService(rooms, event -> {});
    private final UserPrincipal owner = new UserPrincipal(1, "Mira", Role.INTERVIEWER);
    private final UserPrincipal candidate = new UserPrincipal(2, "Kai", Role.CANDIDATE);
    private final Room room = new Room("ABCD2345", owner.id());

    @Test
    void rolesCannotBeSwapped() {
        assertThatThrownBy(() -> service.create(candidate)).hasMessageContaining("403");
        assertThatThrownBy(() -> service.join(room.getCode(), owner)).hasMessageContaining("403");
        verifyNoInteractions(rooms);
    }

    @Test
    void onlyAdmittedCandidateCanRejoinUntilRoomEnds() {
        ReflectionTestUtils.setField(room, "id", 7L);
        when(rooms.findByCode(room.getCode())).thenReturn(Optional.of(room));
        when(rooms.findForUpdateById(7L)).thenReturn(Optional.of(room));
        assertThat(service.join("abcd2345", candidate).status()).isEqualTo(RoomStatus.ACTIVE);
        assertThat(service.join("abcd2345", candidate).candidateId()).isEqualTo(2L);
        var other = new UserPrincipal(3, "Priya", Role.CANDIDATE);
        assertThatThrownBy(() -> service.join("abcd2345", other)).hasMessageContaining("409");
        assertThatThrownBy(() -> service.end(7, candidate)).hasMessageContaining("403");
        assertThat(service.end(7, owner).endedAt()).isNotNull();
        assertThatThrownBy(() -> service.join("abcd2345", candidate)).hasMessageContaining("409");
    }

    @Test
    void rejectsNonMemberAndWrongOwner() {
        when(rooms.findById(7L)).thenReturn(Optional.of(room));
        when(rooms.findForUpdateById(7L)).thenReturn(Optional.of(room));
        assertThatThrownBy(() -> service.get(7, candidate)).hasMessageContaining("403");
        assertThatThrownBy(() -> service.end(7, new UserPrincipal(4, "Lee", Role.INTERVIEWER)))
                .hasMessageContaining("403");
    }
}
