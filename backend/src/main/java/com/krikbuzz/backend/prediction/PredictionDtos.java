package com.krikbuzz.backend.prediction;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class PredictionDtos {

    private PredictionDtos() {
    }

    public record CreatePredictionRequest(
            @NotNull(message = "Innings is required")
            @Min(value = 1, message = "Innings must be 1 or 2")
            @Max(value = 2, message = "Innings must be 1 or 2")
            Integer innings,

            @NotNull(message = "Over is required")
            @Min(value = 0, message = "Over must be 0 or greater")
            Integer over,

            @NotBlank(message = "Bucket is required")
            String bucket
    ) {
    }

    public record PredictionResponse(
            String id,
            String matchId,
            int cycle,
            int innings,
            int over,
            String bucket,
            boolean settled,
            Integer actualRuns,
            String actualBucket,
            int pointsAwarded,
            Instant createdAt
    ) {
        public static PredictionResponse from(PredictionDocument p) {
            return new PredictionResponse(
                    p.getId(),
                    p.getMatchId(),
                    p.getCycle(),
                    p.getInnings(),
                    p.getOver(),
                    p.getBucket(),
                    p.isSettled(),
                    p.getActualRuns(),
                    p.getActualBucket(),
                    p.getPointsAwarded(),
                    p.getCreatedAt()
            );
        }
    }

    public record LeaderboardEntry(
            int rank,
            String userId,
            String name,
            int points,
            int predictionsSettled,
            int exactHits
    ) {
    }

    public record LeaderboardResponse(
            String matchId,
            List<LeaderboardEntry> leaderboard
    ) {
    }
}
