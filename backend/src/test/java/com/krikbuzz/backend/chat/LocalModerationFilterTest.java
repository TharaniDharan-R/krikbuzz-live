package com.krikbuzz.backend.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LocalModerationFilterTest {

    private final LocalModerationFilter filter = new LocalModerationFilter();

    @Test
    void blocksAbusiveMessagesAndAllowsCricketBanter() {
        assertTrue(filter.isAbusive("You are an idiot!!"));
        assertTrue(filter.isAbusive("STUPID bowling"));
        assertFalse(filter.isAbusive("What a massive six! Go Chennai!"));
        assertFalse(filter.isAbusive("Great yorker by Bumrah"));
    }
}
