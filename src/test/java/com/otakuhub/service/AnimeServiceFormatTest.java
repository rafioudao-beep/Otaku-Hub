package com.otakuhub.service;

import static com.otakuhub.service.AnimeService.formatEnum;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AnimeServiceFormatTest {

    @Test
    void keepsAcronyms() {
        assertEquals("TV", formatEnum("TV", "Unknown"));
        assertEquals("OVA", formatEnum("OVA", "Unknown"));
    }

    @Test
    void titleCasesWords() {
        assertEquals("TV Short", formatEnum("TV_SHORT", "Unknown"));
        assertEquals("Not Yet Released", formatEnum("NOT_YET_RELEASED", "Unknown"));
    }

    @Test
    void nullOrEmptyGivesDefault() {
        assertEquals("Unknown", formatEnum(null, "Unknown"));
        assertEquals("Unknown", formatEnum("", "Unknown"));
    }
}
