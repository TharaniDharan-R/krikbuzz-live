package com.krikbuzz.backend.match;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BallCommentaryRepository extends MongoRepository<BallCommentaryDocument, String> {
    Optional<BallCommentaryDocument> findByMatchIdAndSeq(String matchId, long seq);
    List<BallCommentaryDocument> findByMatchIdAndSeqIn(String matchId, Collection<Long> seqs);
}
