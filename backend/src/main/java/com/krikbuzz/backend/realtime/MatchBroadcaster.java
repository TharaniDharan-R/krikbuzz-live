package com.krikbuzz.backend.realtime;

import com.krikbuzz.backend.chat.ChatDtos;
import com.krikbuzz.backend.match.MatchDtos;
import com.krikbuzz.backend.prediction.PredictionDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MatchBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(MatchBroadcaster.class);

    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Set<ClientSessionState>> matchSessions = new ConcurrentHashMap<>();

    public MatchBroadcaster(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void register(ClientSessionState state) {
        matchSessions.computeIfAbsent(state.getMatchId(), k -> ConcurrentHashMap.newKeySet()).add(state);
    }

    public void unregister(ClientSessionState state) {
        if (state == null) {
            return;
        }
        Set<ClientSessionState> set = matchSessions.get(state.getMatchId());
        if (set != null) {
            set.remove(state);
        }
    }

    public String serializeBallEvent(MatchDtos.BallResponse ball) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("type", "ball");
        msg.put("matchId", ball.matchId());
        msg.put("seq", ball.seq());
        msg.put("cycle", ball.cycle());
        msg.put("innings", ball.innings());
        msg.put("over", ball.over());
        msg.put("ball", ball.ball());
        msg.put("runs", ball.runs());
        msg.put("batRuns", ball.batRuns());
        msg.put("extraRuns", ball.extraRuns());
        msg.put("extraType", ball.extraType());
        msg.put("legal", ball.legal());
        msg.put("wicket", ball.wicket());
        msg.put("dismissalType", ball.dismissalType());
        msg.put("batsman", ball.batsman());
        msg.put("bowler", ball.bowler());
        msg.put("battingTeam", ball.battingTeam());
        msg.put("totalRuns", ball.totalRuns());
        msg.put("totalWickets", ball.totalWickets());
        msg.put("legalBallsInInnings", ball.legalBallsInInnings());
        msg.put("runRate", ball.runRate());
        msg.put("oversDisplay", ball.oversDisplay());
        msg.put("eventLabel", ball.eventLabel());
        msg.put("commentary", ball.commentary());
        msg.put("createdAt", ball.createdAt());
        return objectMapper.writeValueAsString(msg);
    }

    public void broadcastBall(String matchId, MatchDtos.BallResponse ball) {
        Set<ClientSessionState> sessions = matchSessions.get(matchId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String payload = serializeBallEvent(ball);
        for (ClientSessionState state : sessions) {
            try {
                state.onBallEvent(ball.seq(), payload);
            } catch (Exception ex) {
                log.debug("Dropping broken WS session {}: {}", state.getId(), ex.getMessage());
                unregister(state);
            }
        }
    }

    public void broadcastState(String matchId, MatchDtos.MatchStateResponse matchState) {
        broadcastAuxiliary(matchId, Map.of("type", "state", "state", matchState));
    }

    public void broadcastCommentary(String matchId, long seq, String commentary) {
        broadcastAuxiliary(matchId, Map.of(
                "type", "commentary",
                "matchId", matchId,
                "seq", seq,
                "text", commentary
        ));
    }

    public void broadcastChat(String matchId, ChatDtos.ChatMessageResponse chatMessage) {
        broadcastAuxiliary(matchId, Map.of(
                "type", "chat",
                "matchId", matchId,
                "message", chatMessage
        ));
    }

    public void broadcastLeaderboard(String matchId, List<PredictionDtos.LeaderboardEntry> leaderboard) {
        broadcastAuxiliary(matchId, Map.of(
                "type", "leaderboard",
                "matchId", matchId,
                "leaderboard", leaderboard
        ));
    }

    private void broadcastAuxiliary(String matchId, Object event) {
        Set<ClientSessionState> sessions = matchSessions.get(matchId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String payload = objectMapper.writeValueAsString(event);
        for (ClientSessionState state : sessions) {
            try {
                state.sendLiveAuxiliary(payload);
            } catch (Exception ex) {
                log.debug("Failed auxiliary WS send to {}: {}", state.getId(), ex.getMessage());
                unregister(state);
            }
        }
    }
}
