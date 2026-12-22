package com.krikbuzz.backend.ai;

import com.krikbuzz.backend.match.BallDocument;

import java.util.List;
import java.util.Optional;

public class NoOpAiProvider implements AiProvider {

    @Override
    public String providerName() {
        return "local-fallback";
    }

    @Override
    public Optional<String> generateBallCommentary(BallDocument ball) {
        return Optional.empty();
    }

    @Override
    public Optional<Boolean> moderateChatMessage(String text) {
        return Optional.empty();
    }

    @Override
    public Optional<String> classifyMatchQuestion(String question, List<String> knownPlayers) {
        return Optional.empty();
    }

    @Override
    public Optional<String> phraseGroundedAnswer(String question, String verifiedFacts) {
        return Optional.empty();
    }
}
