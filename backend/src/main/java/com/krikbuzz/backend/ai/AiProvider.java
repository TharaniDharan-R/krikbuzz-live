package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.BallDocument;

import java.util.List;
import java.util.Optional;

/**
 * Provider-agnostic AI interface so Gemini, Groq, or a local fallback
 * can be swapped purely through environment variables.
 */
public interface AiProvider {

    String providerName();

    Optional<String> generateBallCommentary(BallDocument ball);

    /**
     * Returns Optional.of(true) if abusive, Optional.of(false) if safe,
     * or Optional.empty() when unavailable (triggers local fallback filter).
     */
    Optional<Boolean> moderateChatMessage(String text);

    /**
     * Returns a short structured intent line such as:
     * TOP_SCORER | NONE
     * PLAYER_RUNS | Virat Sharma
     */
    Optional<String> classifyMatchQuestion(String question, List<String> knownPlayers);

    /**
     * Turns already-verified facts computed by Java into a concise natural answer.
     */
    Optional<String> phraseGroundedAnswer(String question, String verifiedFacts);
}
