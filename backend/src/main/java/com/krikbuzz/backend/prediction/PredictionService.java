package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.auth.AuthDtos;
import com.krikbuzz.backend.exception.ApiException;
import com.krikbuzz.backend.match.BallRepository;
import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchLockManager;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.realtime.MatchBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class PredictionService {

    private static final Logger log = LoggerFactory.getLogger(PredictionService.class);

    private final PredictionRepository predictionRepository;
    private final MatchService matchService;
    private final BallRepository ballRepository;
    private final MatchLockManager lockManager;
    private final MongoTemplate mongoTemplate;
    private final MatchBroadcaster broadcaster;

    public PredictionService(
            PredictionRepository predictionRepository,
            MatchService matchService,
            BallRepository ballRepository,
            MatchLockManager lockManager,
            MongoTemplate mongoTemplate,
            MatchBroadcaster broadcaster
    ) {
        this.predictionRepository = predictionRepository;
        this.matchService = matchService;
        this.ballRepository = ballRepository;
        this.lockManager = lockManager;
        this.mongoTemplate = mongoTemplate;
        this.broadcaster = broadcaster;
    }

    public PredictionDtos.PredictionResponse createPrediction(
            String matchId,
            AuthDtos.AuthUserPrincipal user,
            PredictionDtos.CreatePredictionRequest request
    ) {
        PredictionBucket bucket = PredictionBucket.fromLabel(request.bucket());
        int targetInnings = request.innings();
        int targetOver = request.over();

        ReentrantLock lock = lockManager.getLock(matchId);
        lock.lock();
        try {
            MatchDocument match = matchService.requireMatch(matchId);

            if (targetOver < 0 || targetOver >= match.getTotalOversPerInnings()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_OVER",
                        "Over must be between 0 and " + (match.getTotalOversPerInnings() - 1)
                );
            }

            int cycle = match.getCycle();

            // Server-side locking rule: reject if innings/over has already started or passed.
            if (targetInnings < match.getInnings()) {
                throw new ApiException(HttpStatus.CONFLICT, "PREDICTION_LOCKED", "That innings has already finished");
            }
            if (targetInnings == match.getInnings()) {
                boolean alreadyStarted = targetOver < match.getOver()
                        || ballRepository.existsByMatchIdAndCycleAndInningsAndOver(matchId, cycle, targetInnings, targetOver);
                if (alreadyStarted) {
                    throw new ApiException(
                            HttpStatus.CONFLICT,
                            "PREDICTION_LOCKED",
                            "Predictions for over " + (targetOver + 1) + " are locked because it has already started"
                    );
                }
            }

            if (predictionRepository.existsByUserIdAndMatchIdAndCycleAndInningsAndOver(
                    user.id(), matchId, cycle, targetInnings, targetOver)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "ALREADY_PREDICTED",
                        "You have already predicted for innings " + targetInnings + ", over " + (targetOver + 1)
                );
            }

            PredictionDocument doc = new PredictionDocument();
            doc.setUserId(user.id());
            doc.setUserName(user.name());
            doc.setMatchId(matchId);
            doc.setCycle(cycle);
            doc.setInnings(targetInnings);
            doc.setOver(targetOver);
            doc.setBucket(bucket.getLabel());
            doc.setSettled(false);
            doc.setPointsAwarded(0);
            doc.setCreatedAt(Instant.now());

            try {
                doc = predictionRepository.save(doc);
            } catch (DuplicateKeyException ex) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "ALREADY_PREDICTED",
                        "You have already predicted for this over"
                );
            }

            return PredictionDtos.PredictionResponse.from(doc);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Idempotently scores every unsettled prediction for a completed over.
     */
    public void settleOver(String matchId, int cycle, int innings, int over, int overRuns) {
        List<PredictionDocument> pending =
                predictionRepository.findByMatchIdAndCycleAndInningsAndOverAndSettledFalse(matchId, cycle, innings, over);
        if (pending.isEmpty()) {
            return;
        }

        PredictionBucket actual = PredictionBucket.fromRuns(overRuns);
        Instant now = Instant.now();
        int settledCount = 0;

        for (PredictionDocument pred : pending) {
            PredictionBucket guessed = PredictionBucket.fromLabel(pred.getBucket());
            int points = guessed.scoreAgainst(actual);

            Query query = Query.query(Criteria.where("_id").is(pred.getId()).and("settled").is(false));
            Update update = new Update()
                    .set("settled", true)
                    .set("actualRuns", overRuns)
                    .set("actualBucket", actual.getLabel())
                    .set("pointsAwarded", points)
                    .set("settledAt", now);

            long modified = mongoTemplate.updateFirst(query, update, PredictionDocument.class).getModifiedCount();
            settledCount += (int) modified;
        }

        if (settledCount > 0) {
            log.info("Settled {} predictions for match={} cycle={} inn={} over={} runs={} ({})",
                    settledCount, matchId, cycle, innings, over, overRuns, actual.getLabel());
            broadcaster.broadcastLeaderboard(matchId, getLeaderboard(matchId).leaderboard());
        }
    }

    public PredictionDtos.LeaderboardResponse getLeaderboard(String matchId) {
        matchService.requireMatch(matchId);
        List<PredictionDocument> settled = predictionRepository.findByMatchIdAndSettledTrue(matchId);

        class Acc {
            String userId;
            String name;
            int points;
            int count;
            int exactHits;
        }

        Map<String, Acc> byUser = new HashMap<>();
        for (PredictionDocument p : settled) {
            Acc acc = byUser.computeIfAbsent(p.getUserId(), id -> {
                Acc a = new Acc();
                a.userId = id;
                a.name = p.getUserName() != null ? p.getUserName() : "Fan";
                return a;
            });
            acc.points += p.getPointsAwarded();
            acc.count += 1;
            if (p.getPointsAwarded() == 10) {
                acc.exactHits += 1;
            }
        }

        List<Acc> sorted = new ArrayList<>(byUser.values());
        sorted.sort(Comparator.comparingInt((Acc a) -> a.points).reversed()
                .thenComparingInt((Acc a) -> a.exactHits).reversed()
                .thenComparing(a -> a.name));

        List<PredictionDtos.LeaderboardEntry> entries = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Acc a = sorted.get(i);
            entries.add(new PredictionDtos.LeaderboardEntry(
                    i + 1, a.userId, a.name, a.points, a.count, a.exactHits
            ));
        }
        return new PredictionDtos.LeaderboardResponse(matchId, entries);
    }

    public List<PredictionDtos.PredictionResponse> getMyPredictions(String matchId, String userId) {
        return predictionRepository.findByUserIdAndMatchIdOrderByCreatedAtDesc(userId, matchId).stream()
                .limit(20)
                .map(PredictionDtos.PredictionResponse::from)
                .toList();
    }
}
