package com.krikbuzz.backend.match;

import com.krikbuzz.backend.simulator.MatchSimulatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final MatchSimulatorService simulatorService;

    public MatchController(MatchService matchService, MatchSimulatorService simulatorService) {
        this.matchService = matchService;
        this.simulatorService = simulatorService;
    }

    @GetMapping
    public List<MatchDtos.MatchSummaryResponse> listMatches() {
        return matchService.listMatches();
    }

    @GetMapping("/{id}/state")
    public MatchDtos.MatchStateResponse getState(@PathVariable("id") String matchId) {
        return matchService.getMatchState(matchId);
    }

    @GetMapping("/{id}/balls")
    public MatchDtos.BallsListResponse getBalls(
            @PathVariable("id") String matchId,
            @RequestParam(name = "since", defaultValue = "0") long since
    ) {
        return matchService.getBallsSince(matchId, since);
    }

    @PostMapping("/{id}/simulate")
    public MatchDtos.SimulateResponse simulate(
            @PathVariable("id") String matchId,
            @RequestBody(required = false) MatchDtos.SimulateRequest request
    ) {
        return simulatorService.controlSimulation(matchId, request);
    }
}
