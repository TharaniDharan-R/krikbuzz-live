package com.krikbuzz.backend.match;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class MatchDtos {

    private MatchDtos() {
    }

    public record MatchSummaryResponse(
            String matchId,
            String title,
            String teamA,
            String teamB,
            String status,
            int cycle,
            int innings,
            int over,
            int totalOversPerInnings,
            int runs,
            int wickets,
            int legalBalls,
            String oversDisplay,
            double runRate,
            long lastSeq,
            String battingTeam,
            String bowlingTeam,
            boolean paused,
            Instant updatedAt
    ) {
    }

    public record MatchStateResponse(
            String matchId,
            String title,
            String teamA,
            String teamB,
            String status,
            int cycle,
            int innings,
            int over,
            int totalOversPerInnings,
            int runs,
            int wickets,
            int legalBalls,
            String oversDisplay,
            double runRate,
            long lastSeq,
            int firstInningsRuns,
            int firstInningsWickets,
            int firstInningsLegalBalls,
            Integer target,
            Double requiredRunRate,
            String battingTeam,
            String bowlingTeam,
            String striker,
            String nonStriker,
            String bowler,
            String lastBallText,
            boolean paused,
            Map<String, MatchDocument.BattingStat> battingStats,
            Map<String, MatchDocument.BowlingStat> bowlingStats,
            Instant updatedAt
    ) {
    }

    public record BallResponse(
            String matchId,
            long seq,
            int cycle,
            int innings,
            int over,
            int ball,
            int runs,
            int batRuns,
            int extraRuns,
            String extraType,
            boolean legal,
            boolean wicket,
            String dismissalType,
            String batsman,
            String bowler,
            String battingTeam,
            int totalRuns,
            int totalWickets,
            int legalBallsInInnings,
            double runRate,
            String oversDisplay,
            String eventLabel,
            String commentary,
            Instant createdAt
    ) {
        public static BallResponse from(BallDocument b, String commentary) {
            return new BallResponse(
                    b.getMatchId(),
                    b.getSeq(),
                    b.getCycle(),
                    b.getInnings(),
                    b.getOver(),
                    b.getBall(),
                    b.getRuns(),
                    b.getBatRuns(),
                    b.getExtraRuns(),
                    b.getExtraType(),
                    b.isLegal(),
                    b.isWicket(),
                    b.getDismissalType(),
                    b.getBatsman(),
                    b.getBowler(),
                    b.getBattingTeam(),
                    b.getTotalRuns(),
                    b.getTotalWickets(),
                    b.getLegalBallsInInnings(),
                    b.getRunRate(),
                    b.getOversDisplay(),
                    b.getEventLabel(),
                    commentary,
                    b.getCreatedAt()
            );
        }
    }

    public record BallsListResponse(List<BallResponse> balls) {
    }

    public record SimulateRequest(String action, Integer count) {
    }

    public record SimulateResponse(
            String matchId,
            String action,
            boolean paused,
            long lastSeq,
            int cycle,
            int innings,
            int over,
            int runs,
            int wickets,
            String message
    ) {
    }
}
