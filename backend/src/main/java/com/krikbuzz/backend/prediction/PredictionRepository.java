package com.krikbuzz.backend.prediction;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PredictionRepository extends MongoRepository<PredictionDocument, String> {
    List<PredictionDocument> findByMatchIdAndCycleAndInningsAndOverAndSettledFalse(
            String matchId, int cycle, int innings, int over
    );
    List<PredictionDocument> findByMatchIdAndSettledTrue(String matchId);
    List<PredictionDocument> findByUserIdAndMatchIdOrderByCreatedAtDesc(String userId, String matchId);
    boolean existsByUserIdAndMatchIdAndCycleAndInningsAndOver(
            String userId, String matchId, int cycle, int innings, int over
    );
}
