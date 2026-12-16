package com.otakuhub.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class NavigationHistoryTest {

    @Test
    void startsAtRoot() {
        var history = new NavigationHistory<>("home");
        assertEquals("home", history.current());
        assertEquals(1, history.size());
    }

    @Test
    void pushThenBackReturnsPrevious() {
        var history = new NavigationHistory<>("home");
        history.push("a");
        history.push("b");
        assertEquals(Optional.of("a"), history.back());
        assertEquals("a", history.current());
    }

    @Test
    void backAtRootReturnsEmptyAndKeepsRoot() {
        var history = new NavigationHistory<>("home");
        assertEquals(Optional.empty(), history.back());
        assertEquals("home", history.current());
    }

    @Test
    void pushingCurrentAgainIsIgnored() {
        var history = new NavigationHistory<>("home");
        assertTrue(history.push("a"));
        assertFalse(history.push("a"));
        assertEquals(2, history.size());
    }

    @Test
    void homeClearsAboveRoot() {
        var history = new NavigationHistory<>("home");
        history.push("a");
        history.push("b");
        assertEquals("home", history.home());
        assertEquals(1, history.size());
    }

    @Test
    void homeWhenAtRootKeepsSingleEntry() {
        var history = new NavigationHistory<>("home");
        history.home();
        assertEquals(1, history.size());
    }

    @Test
    void resetToClearsAboveRootAndPushes() {
        var history = new NavigationHistory<>("home");
        history.push("movies");
        history.push("details");

        assertEquals("season", history.resetTo("season"));
        assertEquals(2, history.size());
        assertEquals(Optional.of("home"), history.back());
    }

    @Test
    void resetToRootKeepsSingleEntry() {
        var history = new NavigationHistory<>("home");
        history.push("movies");

        assertEquals("home", history.resetTo("home"));
        assertEquals(1, history.size());
    }
}
