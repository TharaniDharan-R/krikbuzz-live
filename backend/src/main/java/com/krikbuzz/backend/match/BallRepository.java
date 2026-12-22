package com.krikbuzz.backend.match;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BallRepository extends MongoRepository<BallDocument, String> {
    List<BallDocument> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long since);
    List<BallDocument> findByMatchIdAndCycleAndInningsAndOverOrderBySeqAsc(
            String matchId, int cycle, int innings, int over
    );
    List<BallDocument> findTop200ByMatchIdOrderBySeqDesc(String matchId);
    boolean existsByMatchIdAndCycleAndInningsAndOver(String matchId, int cycle, int innings, int over);
}
