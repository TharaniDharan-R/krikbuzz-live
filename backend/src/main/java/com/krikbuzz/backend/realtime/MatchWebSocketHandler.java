package com.krikbuzz.backend.realtime;

import com.krikbuzz.backend.match.MatchDtos;
import com.krikbuzz.backend.match.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MatchWebSocketHandler.class);
    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int BUFFER_SIZE_LIMIT_BYTES = 128 * 1024;

    private final MatchBroadcaster broadcaster;
    private final MatchService matchService;
    private final ConcurrentHashMap<String, ClientSessionState> sessionsById = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(MatchBroadcaster broadcaster, MatchService matchService) {
        this.broadcaster = broadcaster;
        this.matchService = matchService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession rawSession) {
        String matchId = (String) rawSession.getAttributes().getOrDefault(MatchHandshakeInterceptor.ATTR_MATCH_ID, "demo");
        long since = (long) rawSession.getAttributes().getOrDefault(MatchHandshakeInterceptor.ATTR_SINCE, 0L);

        WebSocketSession safeSession = new ConcurrentWebSocketSessionDecorator(
                rawSession, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT_BYTES
        );
        ClientSessionState state = new ClientSessionState(matchId, safeSession, since);
        sessionsById.put(rawSession.getId(), state);

        // Step 1: Register in BUFFERING mode BEFORE querying MongoDB so no live ball can slip through.
        broadcaster.register(state);
        log.info("WS connected session={} matchId={} since={}", rawSession.getId(), matchId, since);

        try {
            // Step 2: Replay stored balls after `since` in strict ascending seq order.
            List<MatchDtos.BallResponse> missed = matchService.getBallsSince(matchId, since).balls();
            for (MatchDtos.BallResponse ball : missed) {
                state.sendReplayedBall(ball.seq(), broadcaster.serializeBallEvent(ball));
            }
            // Step 3: Flush buffered live balls without duplicates and switch to LIVE under lock.
            state.flushBufferAndGoLive();
        } catch (Exception ex) {
            log.warn("WS replay failed for session={} matchId={}: {}", rawSession.getId(), matchId, ex.getMessage());
            cleanup(rawSession.getId());
            try {
                rawSession.close(CloseStatus.SERVER_ERROR);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        cleanup(session.getId());
        log.info("WS disconnected session={} status={}", session.getId(), status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        cleanup(session.getId());
    }

    private void cleanup(String sessionId) {
        ClientSessionState state = sessionsById.remove(sessionId);
        if (state != null) {
            broadcaster.unregister(state);
        }
    }
}
