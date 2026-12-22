package com.krikbuzz.backend.match;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MatchRepository extends MongoRepository<MatchDocument, String> {
    Optional<MatchDocument> findByMatchId(String matchId);
}
