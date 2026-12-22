package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchDtos;
import com.krikbuzz.backend.match.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MatchSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(MatchSimulatorService.class);

    private final MatchWriteService writeService;
    private final MatchService matchService;
    private final boolean enabled;

    public MatchSimulatorService(
            MatchWriteService writeService,
            MatchService matchService,
            @Value("${app.simulator.enabled:true}") boolean enabled
    ) {
        this.writeService = writeService;
        this.matchService = matchService;
        this.enabled = enabled;
    }

    @Scheduled(fixedRateString = "${app.simulator.interval-ms:2500}", initialDelay = 3000)
    public void tickDemoMatch() {
        if (!enabled) {
            return;
        }
        try {
            MatchDocument demo = matchService.requireMatch(DemoScript.DEMO_MATCH_ID);
            if (!demo.isPaused()) {
                writeService.recordNextDelivery(DemoScript.DEMO_MATCH_ID);
            }
        } catch (Exception ex) {
            log.warn("Simulator tick skipped: {}", ex.getMessage());
        }
    }

    public MatchDtos.SimulateResponse controlSimulation(String matchId, MatchDtos.SimulateRequest request) {
        String action = (request == null || request.action() == null || request.action().isBlank())
                ? "tick"
                : request.action().trim().toLowerCase(Locale.ROOT);
        int count = (request == null || request.count() == null)
                ? 1
                : Math.min(12, Math.max(1, request.count()));

        MatchDocument updated;
        String message;
        switch (action) {
            case "pause" -> {
                updated = writeService.setPaused(matchId, true);
                message = "Simulator paused for match " + matchId;
            }
            case "resume", "start" -> {
                updated = writeService.setPaused(matchId, false);
                message = "Simulator resumed for match " + matchId;
            }
            case "restart", "reset" -> {
                updated = writeService.restartCycle(matchId);
                message = "Started new match cycle " + updated.getCycle() + " (seq kept increasing)";
            }
            default -> {
                for (int i = 0; i < count; i++) {
                    writeService.recordNextDelivery(matchId);
                }
                updated = matchService.requireMatch(matchId);
                message = "Generated " + count + " delivery(s) for match " + matchId;
            }
        }

        return new MatchDtos.SimulateResponse(
                updated.getMatchId(),
                action,
                updated.isPaused(),
                updated.getLastSeq(),
                updated.getCycle(),
                updated.getInnings(),
                updated.getOver(),
                updated.getRuns(),
                updated.getWickets(),
                message
        );
    }
}
