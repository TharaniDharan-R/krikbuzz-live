package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.BallCommentaryDocument;
import com.krikbuzz.backend.match.BallCommentaryRepository;
import com.krikbuzz.backend.match.BallDocument;
import com.krikbuzz.backend.realtime.MatchBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class AiCommentaryService {

    private static final Logger log = LoggerFactory.getLogger(AiCommentaryService.class);

    private final AiProvider aiProvider;
    private final BallCommentaryRepository commentaryRepository;
    private final MatchBroadcaster broadcaster;

    public AiCommentaryService(
            AiProvider aiProvider,
            BallCommentaryRepository commentaryRepository,
            MatchBroadcaster broadcaster
    ) {
        this.aiProvider = aiProvider;
        this.commentaryRepository = commentaryRepository;
        this.broadcaster = broadcaster;
    }

    /**
     * Runs strictly off the live delivery thread so LLM latency never delays
     * scoreboard persistence or WebSocket delivery broadcasts.
     */
    @Async("aiTaskExecutor")
    public void generateAndBroadcastCommentary(BallDocument ball) {
        try {
            Optional<String> aiLine = aiProvider.generateBallCommentary(ball);
            String text = aiLine.orElseGet(() -> buildDeterministicCommentary(ball));
            String source = aiLine.isPresent() ? aiProvider.providerName() : "template-fallback";

            BallCommentaryDocument doc = new BallCommentaryDocument(
                    ball.getMatchId(),
                    ball.getSeq(),
                    text,
                    source,
                    Instant.now()
            );
            commentaryRepository.save(doc);
            broadcaster.broadcastCommentary(ball.getMatchId(), ball.getSeq(), text);
        } catch (Exception ex) {
            log.warn("Async commentary failed for match={} seq={}: {}",
                    ball.getMatchId(), ball.getSeq(), ex.getMessage());
        }
    }

    public String buildDeterministicCommentary(BallDocument ball) {
        String overBall = ball.getOver() + "." + ball.getBall();
        if (ball.isWicket()) {
            String dismissal = ball.getDismissalType() != null ? ball.getDismissalType() : "out";
            return overBall + " WICKET! " + ball.getBowler() + " removes " + ball.getBatsman()
                    + " (" + dismissal + "), score moves to " + ball.getTotalRuns() + "/" + ball.getTotalWickets() + ".";
        }
        if ("WIDE".equalsIgnoreCase(ball.getExtraType())) {
            return overBall + " Wide ball from " + ball.getBowler() + ", "
                    + ball.getExtraRuns() + " extra added; delivery does not count as legal.";
        }
        if ("NO_BALL".equalsIgnoreCase(ball.getExtraType())) {
            return overBall + " No-ball by " + ball.getBowler() + "! "
                    + ball.getBatsman() + " takes " + ball.getRuns() + " total runs off it.";
        }
        return switch (ball.getBatRuns()) {
            case 0 -> overBall + " Dot ball — tight line from " + ball.getBowler() + " to " + ball.getBatsman() + ".";
            case 1 -> overBall + " " + ball.getBatsman() + " taps " + ball.getBowler() + " for a quick single.";
            case 2 -> overBall + " Good running between the wickets by " + ball.getBatsman() + " for two runs.";
            case 3 -> overBall + " Placed into the gap, " + ball.getBatsman() + " picks up three runs.";
            case 4 -> overBall + " FOUR! " + ball.getBatsman() + " punches " + ball.getBowler() + " to the boundary.";
            case 6 -> overBall + " SIX! " + ball.getBatsman() + " launches " + ball.getBowler() + " cleanly over the rope!";
            default -> overBall + " " + ball.getBatsman() + " scores " + ball.getRuns() + " runs off " + ball.getBowler() + ".";
        };
    }
}
