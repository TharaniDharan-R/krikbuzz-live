package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.match.ScoringService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AskMatchServiceTest {

    @Test
    void returnsGroundedStatsAndRefusesUnsupportedQuestions() {
        MatchService matchService = mock(MatchService.class);
        MatchDocument match = new MatchDocument();
        match.setMatchId("demo");
        match.setTitle("Chennai Kings XI vs Mumbai Royals XI");
        match.setCycle(1);
        match.setInnings(1);
        match.setTotalOversPerInnings(5);
        match.setBattingTeam("Chennai Kings XI");
        match.setRuns(36);
        match.setWickets(1);
        match.setLegalBallsInInnings(18);

        MatchDocument.BattingStat ruturaj = new MatchDocument.BattingStat("Ruturaj Gaikwad", "Chennai Kings XI");
        ruturaj.setRuns(24);
        ruturaj.setBalls(10);
        ruturaj.setFours(3);
        ruturaj.setSixes(1);
        match.getBattingStats().put("Ruturaj Gaikwad", ruturaj);

        when(matchService.requireMatch("demo")).thenReturn(match);

        AskMatchService ask = new AskMatchService(matchService, new ScoringService(), new NoOpAiProvider());

        String topScorer = ask.answerQuestion("demo", "Who is the top scorer?");
        assertTrue(topScorer.contains("Ruturaj Gaikwad"));
        assertTrue(topScorer.contains("24"));

        String rr = ask.answerQuestion("demo", "What is the current run rate?");
        assertTrue(rr.contains("12.0"));

        String refused = ask.answerQuestion("demo", "What will the weather be next Tuesday in Tokyo?");
        assertTrue(refused.toLowerCase().contains("not available"));

        String refusedTomorrow = ask.answerQuestion("demo", "What is the weather in Tokyo tomorrow?");
        assertTrue(refusedTomorrow.toLowerCase().contains("not available"),
                "Substring 'rr' inside 'tomorrow' must not match RUN_RATE");

        String refusedCover = ask.answerQuestion("demo", "Who will cover the post-match show?");
        assertTrue(refusedCover.toLowerCase().contains("not available"),
                "Substring 'over' inside 'cover' must not match OVERS");
    }
}
