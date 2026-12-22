package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.BallDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GroqAiProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(GroqAiProvider.class);
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";

    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GroqAiProvider(String apiKey, String model, int timeoutMs, ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = Duration.ofMillis(Math.max(1000, timeoutMs));
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
    }

    @Override
    public String providerName() {
        return "groq";
    }

    private Optional<String> callGroq(String prompt) {
        try {
            Map<String, Object> body = Map.of(
                    "model", model,
                    "temperature", 0.2,
                    "max_tokens", 120,
                    "messages", List.of(Map.of("role", "user", "content", prompt))
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GROQ_URL))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Groq API returned HTTP {}", response.statusCode());
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode textNode = root.path("choices").path(0).path("message").path("content");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(textNode.asText().trim());
        } catch (Exception ex) {
            log.warn("Groq API call failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> generateBallCommentary(BallDocument ball) {
        String prompt = """
                Write ONE exciting cricket commentary sentence (max 18 words).
                Use ONLY these exact ball facts; do not invent extra details or stats:
                Bowler: %s, Batter: %s, Over: %d.%d, BatRuns: %d, ExtraType: %s, ExtraRuns: %d, TotalBallRuns: %d, Wicket: %s, Dismissal: %s, ScoreAfter: %d/%d.
                """.formatted(
                ball.getBowler(), ball.getBatsman(), ball.getOver(), ball.getBall(),
                ball.getBatRuns(), ball.getExtraType(), ball.getExtraRuns(), ball.getRuns(),
                ball.isWicket(), ball.getDismissalType() == null ? "none" : ball.getDismissalType(),
                ball.getTotalRuns(), ball.getTotalWickets()
        );
        return callGroq(prompt).map(s -> s.replaceAll("^\"|\"$", ""));
    }

    @Override
    public Optional<Boolean> moderateChatMessage(String text) {
        String prompt = """
                Classify if the following cricket fan chat message contains abuse, slurs, harassment, threats, or severe profanity.
                Reply with ONLY one word: BLOCK or ALLOW.
                Message: %s
                """.formatted(text);
        return callGroq(prompt).map(r -> r.toUpperCase().startsWith("BLOCK"));
    }

    @Override
    public Optional<String> classifyMatchQuestion(String question, List<String> knownPlayers) {
        String prompt = """
                Classify the cricket question into EXACTLY ONE format: INTENT|PLAYER
                Allowed INTENT values: TOP_SCORER, TOP_WICKET_TAKER, PLAYER_STATS, SCORE, RUN_RATE, WICKETS, OVERS, TARGET, LAST_BALL, MATCH_STATUS, UNSUPPORTED.
                Known players: %s
                If no player applies, use NONE.
                Question: %s
                Output only INTENT|PLAYER.
                """.formatted(String.join(", ", knownPlayers), question);
        return callGroq(prompt);
    }

    @Override
    public Optional<String> phraseGroundedAnswer(String question, String verifiedFacts) {
        String prompt = """
                Answer the cricket question concisely in 1-2 sentences using ONLY the verified facts below.
                Do NOT invent, alter, or extrapolate any number or player name.
                Verified facts: %s
                Question: %s
                """.formatted(verifiedFacts, question);
        return callGroq(prompt);
    }
}
