package com.krikbuzz.backend.match;

import com.krikbuzz.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final BallCommentaryRepository commentaryRepository;
    private final ScoringService scoringService;

    public MatchService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            BallCommentaryRepository commentaryRepository,
            ScoringService scoringService
    ) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.commentaryRepository = commentaryRepository;
        this.scoringService = scoringService;
    }

    public List<MatchDtos.MatchSummaryResponse> listMatches() {
        return matchRepository.findAll().stream()
                .map(this::toSummary)
                .toList();
    }

    public MatchDocument requireMatch(String matchId) {
        return matchRepository.findByMatchId(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found: " + matchId));
    }

    public MatchDtos.MatchStateResponse getMatchState(String matchId) {
        return toState(requireMatch(matchId));
    }

    public MatchDtos.BallsListResponse getBallsSince(String matchId, long since) {
        requireMatch(matchId);
        List<BallDocument> balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, Math.max(0, since));
        if (balls.isEmpty()) {
            return new MatchDtos.BallsListResponse(List.of());
        }
        List<Long> seqs = balls.stream().map(BallDocument::getSeq).toList();
        Map<Long, String> commentaryMap = commentaryRepository.findByMatchIdAndSeqIn(matchId, seqs).stream()
                .collect(Collectors.toMap(BallCommentaryDocument::getSeq, BallCommentaryDocument::getText, (a, b) -> a));

        List<MatchDtos.BallResponse> result = balls.stream()
                .map(b -> MatchDtos.BallResponse.from(b, commentaryMap.get(b.getSeq())))
                .toList();
        return new MatchDtos.BallsListResponse(result);
    }

    public MatchDtos.MatchSummaryResponse toSummary(MatchDocument m) {
        return new MatchDtos.MatchSummaryResponse(
                m.getMatchId(),
                m.getTitle(),
                m.getTeamA(),
                m.getTeamB(),
                m.getStatus(),
                m.getCycle(),
                m.getInnings(),
                m.getOver(),
                m.getTotalOversPerInnings(),
                m.getRuns(),
                m.getWickets(),
                m.getLegalBallsInInnings(),
                scoringService.formatOvers(m.getLegalBallsInInnings()),
                scoringService.calculateRunRate(m.getRuns(), m.getLegalBallsInInnings()),
                m.getLastSeq(),
                m.getBattingTeam(),
                m.getBowlingTeam(),
                m.isPaused(),
                m.getUpdatedAt()
        );
    }

    public MatchDtos.MatchStateResponse toState(MatchDocument m) {
        Integer target = null;
        Double reqRate = null;
        if (m.getInnings() == 2) {
            target = m.getFirstInningsRuns() + 1;
            int remainingRuns = Math.max(0, target - m.getRuns());
            int remainingBalls = Math.max(0, (m.getTotalOversPerInnings() * 6) - m.getLegalBallsInInnings());
            if (remainingBalls > 0) {
                reqRate = scoringService.calculateRunRate(remainingRuns, remainingBalls);
            } else {
                reqRate = 0.0;
            }
        }

        return new MatchDtos.MatchStateResponse(
                m.getMatchId(),
                m.getTitle(),
                m.getTeamA(),
                m.getTeamB(),
                m.getStatus(),
                m.getCycle(),
                m.getInnings(),
                m.getOver(),
                m.getTotalOversPerInnings(),
                m.getRuns(),
                m.getWickets(),
                m.getLegalBallsInInnings(),
                scoringService.formatOvers(m.getLegalBallsInInnings()),
                scoringService.calculateRunRate(m.getRuns(), m.getLegalBallsInInnings()),
                m.getLastSeq(),
                m.getFirstInningsRuns(),
                m.getFirstInningsWickets(),
                m.getFirstInningsLegalBalls(),
                target,
                reqRate,
                m.getBattingTeam(),
                m.getBowlingTeam(),
                m.getStriker(),
                m.getNonStriker(),
                m.getBowler(),
                m.getLastBallText(),
                m.isPaused(),
                m.getBattingStats(),
                m.getBowlingStats(),
                m.getUpdatedAt()
        );
    }
}
