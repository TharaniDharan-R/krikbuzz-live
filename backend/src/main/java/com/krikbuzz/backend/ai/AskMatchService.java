package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.MatchDocument;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.match.ScoringService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Grounded "Ask the Match" service:
 * 1) AI (or keyword fallback) identifies intent + optional player name.
 * 2) Java reads verified MatchDocument statistics directly from MongoDB.
 * 3) Answer is strictly grounded in those facts; unknown stats are refused.
 */
@Service
public class AskMatchService {

    private final MatchService matchService;
    private final ScoringService scoringService;
    private final AiProvider aiProvider;

    public AskMatchService(MatchService matchService, ScoringService scoringService, AiProvider aiProvider) {
        this.matchService = matchService;
        this.scoringService = scoringService;
        this.aiProvider = aiProvider;
    }

    public String answerQuestion(String matchId, String question) {
        MatchDocument match = matchService.requireMatch(matchId);

        List<String> knownPlayers = new ArrayList<>();
        knownPlayers.addAll(match.getBattingStats().keySet());
        for (String b : match.getBowlingStats().keySet()) {
            if (!knownPlayers.contains(b)) {
                knownPlayers.add(b);
            }
        }

        String intent = "UNSUPPORTED";
        String matchedPlayer = null;

        Optional<String> aiClassification = aiProvider.classifyMatchQuestion(question, knownPlayers);
        if (aiClassification.isPresent()) {
            String[] parts = aiClassification.get().split("\\|", 2);
            intent = parts[0].trim().toUpperCase(Locale.ROOT);
            if (parts.length > 1 && !"NONE".equalsIgnoreCase(parts[1].trim())) {
                matchedPlayer = findPlayer(parts[1].trim(), knownPlayers);
            }
        }

        // Deterministic fallback if AI is disabled or returned unsupported/ambiguous.
        if ("UNSUPPORTED".equals(intent)) {
            FallbackIntent fb = classifyLocally(question, knownPlayers);
            intent = fb.intent;
            matchedPlayer = fb.player;
        }

        String verifiedFacts = computeVerifiedFacts(match, intent, matchedPlayer, question);
        if (verifiedFacts == null) {
            return "I can only answer questions using verified live match data for " + match.getTitle()
                    + ". That information is not available in the current match record.";
        }

        return aiProvider.phraseGroundedAnswer(question, verifiedFacts).orElse(verifiedFacts);
    }

    private record FallbackIntent(String intent, String player) {
    }

    private static final Pattern RR_PATTERN = Pattern.compile("\\b(rr|crr|run rate)\\b");
    private static final Pattern OVER_PATTERN = Pattern.compile("\\bovers?\\b");

    private FallbackIntent classifyLocally(String rawQuestion, List<String> knownPlayers) {
        String q = rawQuestion.toLowerCase(Locale.ROOT);
        String player = findPlayerMentionedIn(q, knownPlayers);

        if (q.contains("top scorer") || q.contains("highest scorer") || q.contains("most runs") || q.contains("leading scorer")) {
            return new FallbackIntent("TOP_SCORER", null);
        }
        if (q.contains("top wicket") || q.contains("most wickets") || q.contains("best bowler") || q.contains("leading wicket")) {
            return new FallbackIntent("TOP_WICKET_TAKER", null);
        }
        if (player != null) {
            return new FallbackIntent("PLAYER_STATS", player);
        }
        if (RR_PATTERN.matcher(q).find()) {
            return new FallbackIntent("RUN_RATE", null);
        }
        if (q.contains("target") || q.contains("need to win") || q.contains("chase")) {
            return new FallbackIntent("TARGET", null);
        }
        if (q.contains("wicket")) {
            return new FallbackIntent("WICKETS", null);
        }
        if (OVER_PATTERN.matcher(q).find()) {
            return new FallbackIntent("OVERS", null);
        }
        if (q.contains("last ball") || q.contains("previous ball") || q.contains("latest")) {
            return new FallbackIntent("LAST_BALL", null);
        }
        if (q.contains("score") || q.contains("how many runs") || q.contains("total runs") || q.contains("runs scored")) {
            return new FallbackIntent("SCORE", null);
        }
        if (q.contains("who is batting") || q.contains("striker") || q.contains("bowler") || q.contains("status")) {
            return new FallbackIntent("MATCH_STATUS", null);
        }
        return new FallbackIntent("UNSUPPORTED", null);
    }

    private String findPlayer(String candidate, List<String> knownPlayers) {
        String norm = candidate.toLowerCase(Locale.ROOT);
        for (String p : knownPlayers) {
            if (p.equalsIgnoreCase(candidate) || p.toLowerCase(Locale.ROOT).contains(norm)) {
                return p;
            }
        }
        return null;
    }

    private String findPlayerMentionedIn(String normalizedQuestion, List<String> knownPlayers) {
        for (String p : knownPlayers) {
            String full = p.toLowerCase(Locale.ROOT);
            if (normalizedQuestion.contains(full)) {
                return p;
            }
            for (String token : full.split("\\s+")) {
                if (token.length() >= 4 && normalizedQuestion.contains(token)) {
                    return p;
                }
            }
        }
        return null;
    }

    private String computeVerifiedFacts(MatchDocument match, String intent, String player, String rawQuestion) {
        double rr = scoringService.calculateRunRate(match.getRuns(), match.getLegalBallsInInnings());
        String overs = scoringService.formatOvers(match.getLegalBallsInInnings());

        return switch (intent) {
            case "TOP_SCORER" -> {
                var best = match.getBattingStats().values().stream()
                        .max(Comparator.comparingInt(MatchDocument.BattingStat::getRuns)
                                .thenComparing(s -> -s.getBalls()));
                if (best.isEmpty() || best.get().getRuns() == 0 && match.getLegalBallsInInnings() == 0) {
                    yield "No batting runs have been recorded yet in cycle " + match.getCycle() + ".";
                }
                var b = best.get();
                yield b.getPlayer() + " (" + b.getTeam() + ") is the top scorer in cycle " + match.getCycle()
                        + " with " + b.getRuns() + " runs off " + b.getBalls()
                        + " balls (" + b.getFours() + " fours, " + b.getSixes() + " sixes).";
            }
            case "TOP_WICKET_TAKER" -> {
                var best = match.getBowlingStats().values().stream()
                        .max(Comparator.comparingInt(MatchDocument.BowlingStat::getWickets)
                                .thenComparingInt(s -> -s.getRunsConceded()));
                if (best.isEmpty() || best.get().getWickets() == 0) {
                    yield "No wickets have fallen yet in cycle " + match.getCycle() + ".";
                }
                var bw = best.get();
                yield bw.getPlayer() + " (" + bw.getTeam() + ") leads the wickets in cycle " + match.getCycle()
                        + " with " + bw.getWickets() + " wickets for " + bw.getRunsConceded()
                        + " runs in " + scoringService.formatOvers(bw.getLegalBalls()) + " overs.";
            }
            case "PLAYER_STATS" -> {
                if (player == null) {
                    yield null;
                }
                MatchDocument.BattingStat bat = match.getBattingStats().get(player);
                MatchDocument.BowlingStat bowl = match.getBowlingStats().get(player);
                if (bat == null && bowl == null) {
                    yield null;
                }
                StringBuilder sb = new StringBuilder("In cycle ").append(match.getCycle()).append(", ");
                if (bat != null) {
                    sb.append(bat.getPlayer()).append(" has scored ").append(bat.getRuns())
                            .append(" runs off ").append(bat.getBalls()).append(" balls (")
                            .append(bat.getFours()).append("x4, ").append(bat.getSixes()).append("x6, ")
                            .append(bat.isOut() ? "out" : "not out").append(")");
                }
                if (bowl != null) {
                    if (bat != null) sb.append(" and ");
                    sb.append(bowl.getPlayer()).append(" has bowled ")
                            .append(scoringService.formatOvers(bowl.getLegalBalls()))
                            .append(" overs for ").append(bowl.getRunsConceded())
                            .append(" runs and ").append(bowl.getWickets()).append(" wickets");
                }
                sb.append(".");
                yield sb.toString();
            }
            case "SCORE" -> match.getBattingTeam() + " are " + match.getRuns() + "/" + match.getWickets()
                    + " in " + overs + " overs (innings " + match.getInnings() + ", cycle " + match.getCycle()
                    + "). Current run rate is " + rr + ".";
            case "RUN_RATE" -> "The current run rate is " + rr + " (" + match.getRuns()
                    + " runs in " + match.getLegalBallsInInnings() + " legal balls, " + overs + " overs).";
            case "WICKETS" -> match.getWickets() + " wicket(s) have fallen for " + match.getBattingTeam()
                    + " in innings " + match.getInnings() + " (cycle " + match.getCycle() + ").";
            case "OVERS" -> match.getBattingTeam() + " have played " + overs + " overs out of "
                    + match.getTotalOversPerInnings() + " overs in innings " + match.getInnings() + ".";
            case "TARGET" -> {
                if (match.getInnings() == 1) {
                    yield "The first innings is still in progress (" + match.getBattingTeam()
                            + " " + match.getRuns() + "/" + match.getWickets() + " in " + overs + " overs), so no target is set yet.";
                }
                int target = match.getFirstInningsRuns() + 1;
                int need = Math.max(0, target - match.getRuns());
                int left = Math.max(0, (match.getTotalOversPerInnings() * 6) - match.getLegalBallsInInnings());
                yield "Target is " + target + " runs. " + match.getBattingTeam()
                        + " need " + need + " more runs from " + left + " legal balls.";
            }
            case "LAST_BALL" -> match.getLastBallText() == null
                    ? "No deliveries have been bowled yet in cycle " + match.getCycle() + "."
                    : "The latest delivery was: " + match.getLastBallText() + " (score " + match.getRuns()
                    + "/" + match.getWickets() + " in " + overs + " overs).";
            case "MATCH_STATUS" -> match.getTitle() + " (cycle " + match.getCycle() + ", innings " + match.getInnings()
                    + "): " + match.getBattingTeam() + " " + match.getRuns() + "/" + match.getWickets()
                    + " (" + overs + " ov). Striker: " + match.getStriker()
                    + ", Non-striker: " + match.getNonStriker()
                    + ", Bowler: " + match.getBowler() + ".";
            default -> {
                // Reject obviously ungrounded questions like weather/tickets/future predictions/history outside DB.
                Map<String, MatchDocument.BattingStat> stats = match.getBattingStats();
                String lower = rawQuestion.toLowerCase(Locale.ROOT);
                if (lower.contains("who is winning") && match.getInnings() == 2) {
                    int target = match.getFirstInningsRuns() + 1;
                    int need = Math.max(0, target - match.getRuns());
                    yield match.getBattingTeam() + " are " + match.getRuns() + "/" + match.getWickets()
                            + " chasing " + target + " (need " + need + " runs).";
                }
                if (!stats.isEmpty() && lower.contains("players")) {
                    yield "Tracked batters in cycle " + match.getCycle() + ": " + String.join(", ", stats.keySet()) + ".";
                }
                yield null;
            }
        };
    }
}
