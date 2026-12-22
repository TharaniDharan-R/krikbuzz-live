package com.krikbuzz.backend.chat;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deterministic fallback moderation filter used when the AI provider is unavailable,
 * unconfigured, or times out.
 */
@Component
public class LocalModerationFilter {

    private static final List<String> BLOCKED_TERMS = List.of(
            "idiot",
            "stupid",
            "moron",
            "loser",
            "scam",
            "hate",
            "kill",
            "abuse",
            "fuck",
            "shit",
            "bastard",
            "asshole",
            "bitch",
            "bloody fool",
            "shut up"
    );

    private static final List<Pattern> BLOCKED_PATTERNS = BLOCKED_TERMS.stream()
            .map(term -> Pattern.compile("\\b" + Pattern.quote(term) + "\\b", Pattern.CASE_INSENSITIVE))
            .toList();

    public boolean isAbusive(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        for (Pattern pattern : BLOCKED_PATTERNS) {
            if (pattern.matcher(normalized).find()) {
                return true;
            }
        }
        return false;
    }
}
