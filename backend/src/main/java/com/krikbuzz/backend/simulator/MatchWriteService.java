package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.ai.AiCommentaryService;
import com.krikbuzz.backend.exception.ApiException;
import com.krikbuzz.backend.match.BallDocument;
import com.krikbuzz.backend.match.BallRepository;
import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchDtos;
import com.krikbuzz.backend.match.MatchLockManager;
import com.krikbuzz.backend.match.MatchRepository;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.match.ScoringService;
import com.krikbuzz.backend.prediction.PredictionService;
import com.krikbuzz.backend.realtime.MatchBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Single authoritative writer for cricket deliveries.
 * Uses a per-match fair lock (shared with PredictionService) plus atomic MongoDB
 * sequence allocation so sequence numbers strictly increase forever across loops.
 */
@Service
public class MatchWriteService {

    private static final Logger log = LoggerFactory.getLogger(MatchWriteService.class);

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final MatchService matchService;
    private final ScoringService scoringService;
    private final MatchLockManager lockManager;
    private final MongoTemplate mongoTemplate;
    private final MatchBroadcaster broadcaster;
    private final PredictionService predictionService;
    private final AiCommentaryService aiCommentaryService;
    private final Random random = new Random();

    public record BallOutcome(int batRuns, int extraRuns, String extraType, boolean wicket, String dismissalType) {
    }

    private record PostWriteWork(
            BallDocument savedBall,
            MatchDtos.MatchStateResponse updatedState,
            boolean overCompleted,
            int completedCycle,
            int completedInnings,
            int completedOver,
            int completedOverRuns
    ) {
    }

    public MatchWriteService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            MatchService matchService,
            ScoringService scoringService,
            MatchLockManager lockManager,
            MongoTemplate mongoTemplate,
            MatchBroadcaster broadcaster,
            PredictionService predictionService,
            AiCommentaryService aiCommentaryService
    ) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.matchService = matchService;
        this.scoringService = scoringService;
        this.lockManager = lockManager;
        this.mongoTemplate = mongoTemplate;
        this.broadcaster = broadcaster;
        this.predictionService = predictionService;
        this.aiCommentaryService = aiCommentaryService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(2)
    public void ensureDemoMatchExists() {
        try {
            if (matchRepository.findByMatchId(DemoScript.DEMO_MATCH_ID).isEmpty()) {
                MatchDocument demo = new MatchDocument();
                demo.setMatchId(DemoScript.DEMO_MATCH_ID);
                demo.setTitle(DemoScript.MATCH_TITLE);
                demo.setTeamA(DemoScript.TEAM_A);
                demo.setTeamB(DemoScript.TEAM_B);
                demo.setTotalOversPerInnings(DemoScript.OVERS_PER_INNINGS);
                demo.setStatus("LIVE");
                demo.setCycle(1);
                demo.setLastSeq(0L);
                demo.setPaused(false);
                initInnings(demo, 1, DemoScript.TEAM_A, DemoScript.TEAM_B);
                demo.setUpdatedAt(Instant.now());
                matchRepository.save(demo);
                log.info("Initialized demo match '{}' ({} overs/innings).",
                        DemoScript.DEMO_MATCH_ID, DemoScript.OVERS_PER_INNINGS);
            }
        } catch (Exception ex) {
            log.warn("Could not initialize demo match on startup: {}", ex.getMessage());
        }
    }

    public BallDocument recordNextDelivery(String matchId) {
        PostWriteWork work;
        ReentrantLock lock = lockManager.getLock(matchId);
        lock.lock();
        try {
            work = recordDeliveryLocked(matchId, generateOutcome());
        } finally {
            lock.unlock();
        }
        dispatchPostWrite(work);
        return work.savedBall();
    }

    public MatchDocument setPaused(String matchId, boolean paused) {
        ReentrantLock lock = lockManager.getLock(matchId);
        lock.lock();
        try {
            MatchDocument match = matchService.requireMatch(matchId);
            match.setPaused(paused);
            match.setStatus(paused ? "PAUSED" : "LIVE");
            match.setUpdatedAt(Instant.now());
            MatchDocument saved = matchRepository.save(match);
            broadcaster.broadcastState(matchId, matchService.toState(saved));
            return saved;
        } finally {
            lock.unlock();
        }
    }

    public MatchDocument restartCycle(String matchId) {
        ReentrantLock lock = lockManager.getLock(matchId);
        lock.lock();
        try {
            MatchDocument match = matchService.requireMatch(matchId);
            match.setCycle(match.getCycle() + 1);
            match.setFirstInningsRuns(0);
            match.setFirstInningsWickets(0);
            match.setFirstInningsLegalBalls(0);
            match.getBattingStats().clear();
            match.getBowlingStats().clear();
            match.setPaused(false);
            match.setStatus("LIVE");
            initInnings(match, 1, match.getTeamA(), match.getTeamB());
            match.setLastBallText("New cycle started");
            match.setUpdatedAt(Instant.now());
            MatchDocument saved = matchRepository.save(match);
            broadcaster.broadcastState(matchId, matchService.toState(saved));
            return saved;
        } finally {
            lock.unlock();
        }
    }

    private PostWriteWork recordDeliveryLocked(String matchId, BallOutcome outcome) {
        MatchDocument seqDoc = mongoTemplate.findAndModify(
                Query.query(Criteria.where("matchId").is(matchId)),
                new Update().inc("lastSeq", 1L),
                FindAndModifyOptions.options().returnNew(true),
                MatchDocument.class
        );
        if (seqDoc == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found: " + matchId);
        }

        long seq = seqDoc.getLastSeq();
        MatchDocument match = seqDoc;

        int cycle = match.getCycle();
        int innings = match.getInnings();
        int currentOver = match.getOver();
        String battingTeam = match.getBattingTeam();
        String bowlingTeam = match.getBowlingTeam();
        String striker = match.getStriker();
        String bowler = match.getBowler();

        boolean legal = scoringService.isLegalDelivery(outcome.extraType());
        int totalBallRuns = outcome.batRuns() + outcome.extraRuns();

        int newLegalBalls = match.getLegalBallsInInnings() + (legal ? 1 : 0);
        int ballNumberInOver = legal
                ? ((newLegalBalls % 6 == 0) ? 6 : (newLegalBalls % 6))
                : ((match.getLegalBallsInInnings() % 6) + 1);

        int newRuns = match.getRuns() + totalBallRuns;
        int newWickets = match.getWickets() + (outcome.wicket() ? 1 : 0);
        double newRunRate = scoringService.calculateRunRate(newRuns, newLegalBalls);
        String oversDisplay = scoringService.formatOvers(newLegalBalls);
        String eventLabel = scoringService.buildEventLabel(
                outcome.batRuns(), outcome.extraRuns(), outcome.extraType(), outcome.wicket()
        );

        // Update batting stats
        MatchDocument.BattingStat batStat = match.getBattingStats()
                .computeIfAbsent(striker, name -> new MatchDocument.BattingStat(name, battingTeam));
        if (!"WIDE".equalsIgnoreCase(outcome.extraType())) {
            batStat.setBalls(batStat.getBalls() + 1);
            batStat.setRuns(batStat.getRuns() + outcome.batRuns());
            if (outcome.batRuns() == 4) batStat.setFours(batStat.getFours() + 1);
            if (outcome.batRuns() == 6) batStat.setSixes(batStat.getSixes() + 1);
        }
        if (outcome.wicket()) {
            batStat.setOut(true);
        }

        // Update bowling stats
        MatchDocument.BowlingStat bowlStat = match.getBowlingStats()
                .computeIfAbsent(bowler, name -> new MatchDocument.BowlingStat(name, bowlingTeam));
        bowlStat.setRunsConceded(bowlStat.getRunsConceded() + totalBallRuns);
        if (legal) {
            bowlStat.setLegalBalls(bowlStat.getLegalBalls() + 1);
        }
        if ("WIDE".equalsIgnoreCase(outcome.extraType())) {
            bowlStat.setWides(bowlStat.getWides() + 1);
        } else if ("NO_BALL".equalsIgnoreCase(outcome.extraType())) {
            bowlStat.setNoBalls(bowlStat.getNoBalls() + 1);
        }
        if (outcome.wicket()) {
            bowlStat.setWickets(bowlStat.getWickets() + 1);
        }

        // Persist immutable BallDocument
        BallDocument ball = new BallDocument();
        ball.setMatchId(matchId);
        ball.setSeq(seq);
        ball.setCycle(cycle);
        ball.setInnings(innings);
        ball.setOver(currentOver);
        ball.setBall(ballNumberInOver);
        ball.setRuns(totalBallRuns);
        ball.setBatRuns(outcome.batRuns());
        ball.setExtraRuns(outcome.extraRuns());
        ball.setExtraType(outcome.extraType());
        ball.setLegal(legal);
        ball.setWicket(outcome.wicket());
        ball.setDismissalType(outcome.dismissalType());
        ball.setBatsman(striker);
        ball.setBowler(bowler);
        ball.setBattingTeam(battingTeam);
        ball.setTotalRuns(newRuns);
        ball.setTotalWickets(newWickets);
        ball.setLegalBallsInInnings(newLegalBalls);
        ball.setRunRate(newRunRate);
        ball.setOversDisplay(oversDisplay);
        ball.setEventLabel(eventLabel);
        ball.setCreatedAt(Instant.now());
        BallDocument savedBall = ballRepository.save(ball);

        // Apply state transition
        match.setRuns(newRuns);
        match.setWickets(newWickets);
        match.setLegalBallsInInnings(newLegalBalls);
        match.setLastBallText(currentOver + "." + ballNumberInOver + " " + striker + " - " + eventLabel);

        if (outcome.wicket()) {
            List<String> lineup = DemoScript.battersFor(battingTeam);
            if (match.getNextBatterIndex() < lineup.size()) {
                String nextBatter = lineup.get(match.getNextBatterIndex());
                match.setNextBatterIndex(match.getNextBatterIndex() + 1);
                match.setStriker(nextBatter);
                match.getBattingStats().computeIfAbsent(nextBatter, n -> new MatchDocument.BattingStat(n, battingTeam));
            }
        } else if (outcome.batRuns() % 2 == 1) {
            swapStrike(match);
        }

        int maxBalls = match.getTotalOversPerInnings() * 6;
        boolean overCompleted = legal && (newLegalBalls % 6 == 0);
        int completedOverRuns = 0;

        if (overCompleted) {
            List<BallDocument> overBalls = ballRepository
                    .findByMatchIdAndCycleAndInningsAndOverOrderBySeqAsc(matchId, cycle, innings, currentOver);
            completedOverRuns = overBalls.stream().mapToInt(BallDocument::getRuns).sum();
            swapStrike(match);
            int nextOver = newLegalBalls / 6;
            match.setOver(nextOver);
            if (nextOver < match.getTotalOversPerInnings()) {
                List<String> bowlers = DemoScript.bowlersFor(bowlingTeam);
                match.setBowler(bowlers.get(nextOver % bowlers.size()));
            }
        }

        boolean inningsEnded = newWickets >= 10
                || newLegalBalls >= maxBalls
                || (innings == 2 && newRuns > match.getFirstInningsRuns());

        if (inningsEnded) {
            if (innings == 1) {
                match.setFirstInningsRuns(newRuns);
                match.setFirstInningsWickets(newWickets);
                match.setFirstInningsLegalBalls(newLegalBalls);
                initInnings(match, 2, match.getTeamB(), match.getTeamA());
                match.setLastBallText("Innings break complete — chasing " + (newRuns + 1));
            } else {
                // Loop demo match indefinitely into the next cycle WITHOUT resetting lastSeq.
                int nextCycle = match.getCycle() + 1;
                match.setCycle(nextCycle);
                match.setFirstInningsRuns(0);
                match.setFirstInningsWickets(0);
                match.setFirstInningsLegalBalls(0);
                match.getBattingStats().clear();
                match.getBowlingStats().clear();
                initInnings(match, 1, match.getTeamA(), match.getTeamB());
                match.setLastBallText("Match complete — starting cycle " + nextCycle);
                log.info("Match '{}' completed cycle {}; starting cycle {} (lastSeq={}).",
                        matchId, cycle, nextCycle, seq);
            }
        }

        match.setUpdatedAt(Instant.now());
        MatchDocument savedMatch = matchRepository.save(match);
        return new PostWriteWork(
                savedBall,
                matchService.toState(savedMatch),
                overCompleted,
                cycle,
                innings,
                currentOver,
                completedOverRuns
        );
    }

    private void dispatchPostWrite(PostWriteWork work) {
        BallDocument ball = work.savedBall();
        String matchId = ball.getMatchId();

        // 1. Broadcast live ball immediately (sub-10ms, never waits on AI)
        broadcaster.broadcastBall(matchId, MatchDtos.BallResponse.from(ball, null));
        broadcaster.broadcastState(matchId, work.updatedState());

        // 2. Settle predictions idempotently if an over just ended
        if (work.overCompleted()) {
            try {
                predictionService.settleOver(
                        matchId,
                        work.completedCycle(),
                        work.completedInnings(),
                        work.completedOver(),
                        work.completedOverRuns()
                );
            } catch (Exception ex) {
                log.warn("Failed to settle predictions for match={} seq={}: {}",
                        matchId, ball.getSeq(), ex.getMessage());
            }
        }

        // 3. Trigger async AI commentary off the live thread
        aiCommentaryService.generateAndBroadcastCommentary(ball);
    }

    private void initInnings(MatchDocument match, int innings, String battingTeam, String bowlingTeam) {
        match.setInnings(innings);
        match.setOver(0);
        match.setLegalBallsInInnings(0);
        match.setRuns(0);
        match.setWickets(0);
        match.setBattingTeam(battingTeam);
        match.setBowlingTeam(bowlingTeam);
        List<String> batters = DemoScript.battersFor(battingTeam);
        List<String> bowlers = DemoScript.bowlersFor(bowlingTeam);
        match.setStriker(batters.get(0));
        match.setNonStriker(batters.get(1));
        match.setNextBatterIndex(2);
        match.setBowler(bowlers.get(0));
        match.getBattingStats().computeIfAbsent(batters.get(0), n -> new MatchDocument.BattingStat(n, battingTeam));
        match.getBattingStats().computeIfAbsent(batters.get(1), n -> new MatchDocument.BattingStat(n, battingTeam));
    }

    private void swapStrike(MatchDocument match) {
        String tmp = match.getStriker();
        match.setStriker(match.getNonStriker());
        match.setNonStriker(tmp);
    }

    private BallOutcome generateOutcome() {
        int roll = random.nextInt(100);
        if (roll < 6) {
            return new BallOutcome(0, 1, "WIDE", false, null);
        }
        if (roll < 10) {
            int bat = random.nextBoolean() ? 0 : (random.nextBoolean() ? 1 : 4);
            return new BallOutcome(bat, 1, "NO_BALL", false, null);
        }
        if (roll < 18) {
            String dismissal = DemoScript.DISMISSALS.get(random.nextInt(DemoScript.DISMISSALS.size()));
            return new BallOutcome(0, 0, "NONE", true, dismissal);
        }
        if (roll < 42) {
            return new BallOutcome(0, 0, "NONE", false, null);
        }
        if (roll < 70) {
            return new BallOutcome(1, 0, "NONE", false, null);
        }
        if (roll < 82) {
            return new BallOutcome(2, 0, "NONE", false, null);
        }
        if (roll < 85) {
            return new BallOutcome(3, 0, "NONE", false, null);
        }
        if (roll < 95) {
            return new BallOutcome(4, 0, "NONE", false, null);
        }
        return new BallOutcome(6, 0, "NONE", false, null);
    }
}
