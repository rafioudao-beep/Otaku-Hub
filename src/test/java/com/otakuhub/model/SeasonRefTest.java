package com.otakuhub.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class SeasonRefTest {

    @Test
    void ofUsesQuarters() {
        assertEquals(new SeasonRef(AnimeSeason.WINTER, 2026), SeasonRef.of(LocalDate.of(2026, 1, 15)));
        assertEquals(new SeasonRef(AnimeSeason.WINTER, 2026), SeasonRef.of(LocalDate.of(2026, 3, 31)));
        assertEquals(new SeasonRef(AnimeSeason.SPRING, 2026), SeasonRef.of(LocalDate.of(2026, 4, 1)));
        assertEquals(new SeasonRef(AnimeSeason.SUMMER, 2026), SeasonRef.of(LocalDate.of(2026, 9, 30)));
        assertEquals(new SeasonRef(AnimeSeason.FALL, 2026), SeasonRef.of(LocalDate.of(2026, 12, 16)));
    }

    @Test
    void nextWrapsYear() {
        assertEquals(new SeasonRef(AnimeSeason.WINTER, 2027), new SeasonRef(AnimeSeason.FALL, 2026).next());
        assertEquals(new SeasonRef(AnimeSeason.SUMMER, 2026), new SeasonRef(AnimeSeason.SPRING, 2026).next());
    }

    @Test
    void previousWrapsYear() {
        assertEquals(new SeasonRef(AnimeSeason.FALL, 2026), new SeasonRef(AnimeSeason.WINTER, 2027).previous());
    }

    @Test
    void label() {
        assertEquals("Fall 2026", new SeasonRef(AnimeSeason.FALL, 2026).label());
        assertEquals("Winter", AnimeSeason.WINTER.label());
    }
}
