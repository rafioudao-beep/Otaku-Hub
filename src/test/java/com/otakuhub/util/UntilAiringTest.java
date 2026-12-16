package com.otakuhub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class UntilAiringTest {

    @Test
    void formats() {
        assertEquals("2d 4h", UntilAiring.format(Duration.ofDays(2).plusHours(4).plusMinutes(30)));
        assertEquals("5h 12m", UntilAiring.format(Duration.ofHours(5).plusMinutes(12)));
        assertEquals("12m", UntilAiring.format(Duration.ofMinutes(12).plusSeconds(40)));
        assertEquals("soon", UntilAiring.format(Duration.ofSeconds(59)));
        assertEquals("soon", UntilAiring.format(Duration.ofMinutes(-5)));
    }
}
