package com.krikbuzz.backend.prediction;

import com.krikbuzz.backend.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PredictionBucketTest {

    @Test
    void mapsRunsToCorrectBuckets() {
        assertEquals(PredictionBucket.ZERO_TO_FIVE, PredictionBucket.fromRuns(0));
        assertEquals(PredictionBucket.ZERO_TO_FIVE, PredictionBucket.fromRuns(5));
        assertEquals(PredictionBucket.SIX_TO_TEN, PredictionBucket.fromRuns(6));
        assertEquals(PredictionBucket.SIX_TO_TEN, PredictionBucket.fromRuns(10));
        assertEquals(PredictionBucket.ELEVEN_PLUS, PredictionBucket.fromRuns(11));
        assertEquals(PredictionBucket.ELEVEN_PLUS, PredictionBucket.fromRuns(24));
    }

    @Test
    void awardsCorrectPoints() {
        assertEquals(10, PredictionBucket.SIX_TO_TEN.scoreAgainst(PredictionBucket.SIX_TO_TEN));
        assertEquals(3, PredictionBucket.ZERO_TO_FIVE.scoreAgainst(PredictionBucket.SIX_TO_TEN));
        assertEquals(3, PredictionBucket.ELEVEN_PLUS.scoreAgainst(PredictionBucket.SIX_TO_TEN));
        assertEquals(0, PredictionBucket.ZERO_TO_FIVE.scoreAgainst(PredictionBucket.ELEVEN_PLUS));
        assertEquals(0, PredictionBucket.ELEVEN_PLUS.scoreAgainst(PredictionBucket.ZERO_TO_FIVE));
    }

    @Test
    void rejectsInvalidBucketLabel() {
        assertThrows(ApiException.class, () -> PredictionBucket.fromLabel("1-3"));
        assertThrows(ApiException.class, () -> PredictionBucket.fromLabel(""));
    }
}
