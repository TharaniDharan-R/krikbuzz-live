package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.auth.AuthDtos;
import com.krikbuzz.backend.auth.Role;
import com.krikbuzz.backend.exception.ApiException;
import com.krikbuzz.backend.match.BallRepository;
import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchLockManager;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.realtime.MatchBroadcaster;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PredictionServiceTest {

    @Test
    void rejectsPredictionOnceOverHasStarted() {
        PredictionRepository predRepo = mock(PredictionRepository.class);
        MatchService matchService = mock(MatchService.class);
        BallRepository ballRepo = mock(BallRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        MatchBroadcaster broadcaster = mock(MatchBroadcaster.class);

        MatchDocument match = new MatchDocument();
        match.setMatchId("demo");
        match.setCycle(2);
        match.setInnings(1);
        match.setOver(1);
        match.setTotalOversPerInnings(5);

        when(matchService.requireMatch("demo")).thenReturn(match);
        when(ballRepo.existsByMatchIdAndCycleAndInningsAndOver("demo", 2, 1, 1)).thenReturn(true);

        PredictionService service = new PredictionService(
                predRepo, matchService, ballRepo, new MatchLockManager(), mongoTemplate, broadcaster
        );

        AuthDtos.AuthUserPrincipal fan = new AuthDtos.AuthUserPrincipal("u1", "fan@example.com", "Fan", Role.FAN);
        ApiException ex = assertThrows(ApiException.class, () ->
                service.createPrediction("demo", fan, new PredictionDtos.CreatePredictionRequest(1, 1, "6-10"))
        );
        assertEquals(409, ex.getStatus().value());
        assertEquals("PREDICTION_LOCKED", ex.getCode());
    }
}
