package com.krikbuzz.backend.match;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ScoringService {

    public boolean isLegalDelivery(String extraType) {
        if (extraType == null || extraType.isBlank()) {
            return true;
        }
        String normalized = extraType.trim().toUpperCase();
        return "NONE".equals(normalized);
    }

    public double calculateRunRate(int totalRuns, int legalBalls) {
        if (legalBalls <= 0) {
            return 0.0;
        }
        BigDecimal rr = BigDecimal.valueOf(totalRuns)
                .multiply(BigDecimal.valueOf(6))
                .divide(BigDecimal.valueOf(legalBalls), 2, RoundingMode.HALF_UP);
        return rr.doubleValue();
    }

    public String formatOvers(int legalBalls) {
        if (legalBalls <= 0) {
            return "0.0";
        }
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public String buildEventLabel(int batRuns, int extraRuns, String extraType, boolean wicket) {
        if (wicket) {
            return "W";
        }
        if ("WIDE".equalsIgnoreCase(extraType)) {
            return extraRuns > 1 ? "WD+" + (extraRuns - 1) : "WD";
        }
        if ("NO_BALL".equalsIgnoreCase(extraType)) {
            return batRuns > 0 ? "NB+" + batRuns : "NB";
        }
        if (batRuns == 0 && extraRuns == 0) {
            return "0";
        }
        return String.valueOf(batRuns + extraRuns);
    }
}
