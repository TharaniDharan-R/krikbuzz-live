package com.krikbuzz.backend.realtime;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ClientSessionStateTest {

    @Test
    void replaysMissedBallsBuffersLiveAndDeduplicatesWithoutReordering() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("s1");
        when(session.isOpen()).thenReturn(true);

        List<String> sent = new ArrayList<>();
        doAnswer(inv -> {
            WebSocketMessage<?> msg = inv.getArgument(0);
            sent.add(((TextMessage) msg).getPayload());
            return null;
        }).when(session).sendMessage(any(TextMessage.class));

        ClientSessionState state = new ClientSessionState("demo", session, 9);
        assertTrue(state.isBuffering());

        // Simulate live balls 11 and 12 arriving WHILE database replay is running.
        state.onBallEvent(11, "seq:11");
        state.onBallEvent(12, "seq:12");
        assertTrue(sent.isEmpty(), "Live balls must stay buffered during replay");

        // Replay DB balls 10 and 11 (note: 11 overlaps with buffer!).
        state.sendReplayedBall(10, "seq:10");
        state.sendReplayedBall(11, "seq:11");

        // Flush buffer and transition to LIVE.
        state.flushBufferAndGoLive();
        assertFalse(state.isBuffering());

        // Subsequent live duplicate 12 must be ignored, 13 must pass.
        state.onBallEvent(12, "seq:12");
        state.onBallEvent(13, "seq:13");

        assertEquals(List.of("seq:10", "seq:11", "seq:12", "seq:13"), sent);
        assertEquals(13, state.getLastSentSeq());
    }
}
