package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.exception.ApiException;
import org.springframework.http.HttpStatus;

public enum PredictionBucket {
    ZERO_TO_FIVE("0-5", 0),
    SIX_TO_TEN("6-10", 1),
    ELEVEN_PLUS("11+", 2);

    private final String label;
    private final int order;

    PredictionBucket(String label, int order) {
        this.label = label;
        this.order = order;
    }

    public String getLabel() {
        return label;
    }

    public int getOrder() {
        return order;
    }

    public static PredictionBucket fromLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BUCKET", "Bucket must be one of: 0-5, 6-10, 11+");
        }
        String trimmed = raw.trim();
        for (PredictionBucket b : values()) {
            if (b.label.equals(trimmed)) {
                return b;
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BUCKET", "Invalid bucket '" + raw + "'. Allowed: 0-5, 6-10, 11+");
    }

    public static PredictionBucket fromRuns(int runs) {
        if (runs <= 5) {
            return ZERO_TO_FIVE;
        }
        if (runs <= 10) {
            return SIX_TO_TEN;
        }
        return ELEVEN_PLUS;
    }

    public int scoreAgainst(PredictionBucket actual) {
        int diff = Math.abs(this.order - actual.order);
        if (diff == 0) {
            return 10;
        }
        if (diff == 1) {
            return 3;
        }
        return 0;
    }
}
