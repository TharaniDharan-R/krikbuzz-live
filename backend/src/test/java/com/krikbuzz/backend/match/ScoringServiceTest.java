package com.krikbuzz.backend.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    @Test
    void widesAndNoBallsAreNotLegalDeliveries() {
        assertTrue(scoring.isLegalDelivery(null));
        assertTrue(scoring.isLegalDelivery("NONE"));
        assertFalse(scoring.isLegalDelivery("WIDE"));
        assertFalse(scoring.isLegalDelivery("NO_BALL"));
    }

    @Test
    void runRateIsZeroBeforeAnyLegalBall() {
        assertEquals(0.0, scoring.calculateRunRate(0, 0));
        assertEquals(0.0, scoring.calculateRunRate(5, 0));
    }

    @Test
    void runRateCalculatesAccurately() {
        assertEquals(12.0, scoring.calculateRunRate(12, 6));
        assertEquals(9.0, scoring.calculateRunRate(9, 6));
        assertEquals(7.5, scoring.calculateRunRate(10, 8));
        assertEquals(13.33, scoring.calculateRunRate(20, 9));
    }

    @Test
    void formatsOversProperly() {
        assertEquals("0.0", scoring.formatOvers(0));
        assertEquals("0.5", scoring.formatOvers(5));
        assertEquals("1.0", scoring.formatOvers(6));
        assertEquals("4.3", scoring.formatOvers(27));
    }

    @Test
    void buildsEventLabels() {
        assertEquals("W", scoring.buildEventLabel(0, 0, "NONE", true));
        assertEquals("WD", scoring.buildEventLabel(0, 1, "WIDE", false));
        assertEquals("NB+4", scoring.buildEventLabel(4, 1, "NO_BALL", false));
        assertEquals("0", scoring.buildEventLabel(0, 0, "NONE", false));
        assertEquals("6", scoring.buildEventLabel(6, 0, "NONE", false));
    }
}
