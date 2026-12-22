package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.auth.AuthDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public PredictionDtos.PredictionResponse createPrediction(
            @PathVariable("id") String matchId,
            @AuthenticationPrincipal AuthDtos.AuthUserPrincipal user,
            @Valid @RequestBody PredictionDtos.CreatePredictionRequest request
    ) {
        return predictionService.createPrediction(matchId, user, request);
    }

    @GetMapping("/leaderboard")
    public PredictionDtos.LeaderboardResponse getLeaderboard(@PathVariable("id") String matchId) {
        return predictionService.getLeaderboard(matchId);
    }

    @GetMapping("/predictions/me")
    public List<PredictionDtos.PredictionResponse> getMyPredictions(
            @PathVariable("id") String matchId,
            @AuthenticationPrincipal AuthDtos.AuthUserPrincipal user
    ) {
        return predictionService.getMyPredictions(matchId, user.id());
    }
}
