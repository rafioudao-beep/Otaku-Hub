package com.otakuhub.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class MyListTest {

    private final MutableClock clock = new MutableClock();
    private final List<List<ListEntry>> saved = new ArrayList<>();
    private final MyList list = new MyList(List.of(), clock, saved::add);

    private static Anime anime(int id, int episodes) {
        return new Anime(id, "Anime " + id, "https://img/" + id + ".jpg", 8.0, "TV", "Finished",
                List.of(), episodes, "2023", List.of(), "");
    }

    @Test
    void addingStartsAtZeroAndSaves() {
        list.put(anime(1, 12), ListStatus.WATCHING);

        ListEntry entry = list.get(1).orElseThrow();
        assertEquals(ListStatus.WATCHING, entry.status());
        assertEquals(0, entry.progress());
        assertEquals(12, entry.totalEpisodes());
        assertEquals("Anime 1", entry.title());
        assertEquals(1, saved.size());
    }

    @Test
    void incrementStopsAtTotalAndCompletes() {
        list.put(anime(1, 2), ListStatus.WATCHING);

        list.increment(1);
        assertEquals(1, list.get(1).orElseThrow().progress());
        assertEquals(ListStatus.WATCHING, list.get(1).orElseThrow().status());

        list.increment(1);
        assertEquals(2, list.get(1).orElseThrow().progress());
        assertEquals(ListStatus.COMPLETED, list.get(1).orElseThrow().status());

        list.increment(1);
        assertEquals(2, list.get(1).orElseThrow().progress());
    }

    @Test
    void unknownTotalHasNoLimit() {
        list.put(anime(1, 0), ListStatus.WATCHING);
        for (int i = 0; i < 1200; i++) {
            list.increment(1);
        }
        assertEquals(1200, list.get(1).orElseThrow().progress());
        assertEquals(ListStatus.WATCHING, list.get(1).orElseThrow().status());
    }

    @Test
    void decrementStopsAtZero() {
        list.put(anime(1, 12), ListStatus.WATCHING);
        list.increment(1);
        list.decrement(1);
        list.decrement(1);
        assertEquals(0, list.get(1).orElseThrow().progress());
    }

    @Test
    void completedSetsProgressToTotalAndLeavingKeepsIt() {
        list.put(anime(1, 24), ListStatus.WATCHING);
        list.put(anime(1, 24), ListStatus.COMPLETED);
        assertEquals(24, list.get(1).orElseThrow().progress());

        list.put(anime(1, 24), ListStatus.WATCHING);
        assertEquals(24, list.get(1).orElseThrow().progress());
        assertEquals(ListStatus.WATCHING, list.get(1).orElseThrow().status());
    }

    @Test
    void byStatusMostRecentFirstWithCounts() {
        list.put(anime(1, 12), ListStatus.WATCHING);
        clock.advance();
        list.put(anime(2, 12), ListStatus.WATCHING);
        clock.advance();
        list.put(anime(3, 12), ListStatus.PLAN_TO_WATCH);
        clock.advance();
        list.increment(1);

        assertEquals(List.of(1, 2), list.byStatus(ListStatus.WATCHING).stream().map(ListEntry::animeId).toList());
        assertEquals(2, list.count(ListStatus.WATCHING));
        assertEquals(1, list.count(ListStatus.PLAN_TO_WATCH));
        assertEquals(0, list.count(ListStatus.DROPPED));
    }

    @Test
    void removeAndListeners() {
        AtomicInteger calls = new AtomicInteger();
        list.addListener(calls::incrementAndGet);

        list.put(anime(1, 12), ListStatus.DROPPED);
        list.remove(1);

        assertTrue(list.get(1).isEmpty());
        assertEquals(2, calls.get());
        assertEquals(2, saved.size());
        assertTrue(saved.get(1).isEmpty());
    }

    @Test
    void removedListenerIsNoLongerCalled() {
        AtomicInteger calls = new AtomicInteger();
        Runnable listener = calls::incrementAndGet;
        list.addListener(listener);
        list.removeListener(listener);

        list.put(anime(1, 12), ListStatus.WATCHING);

        assertEquals(0, calls.get());
    }

    @Test
    void updateTotalOnlySavesWhenChanged() {
        list.put(anime(1, 0), ListStatus.WATCHING);
        list.updateTotal(1, 12);
        list.updateTotal(1, 12);

        assertEquals(12, list.get(1).orElseThrow().totalEpisodes());
        assertEquals(2, saved.size());
    }

    @Test
    void actionsOnMissingEntryDoNothing() {
        list.increment(9);
        list.decrement(9);
        list.remove(9);
        list.updateTotal(9, 3);
        assertTrue(saved.isEmpty());
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-16T10:00:00Z");

        void advance() {
            now = now.plusSeconds(60);
        }

        @Override public Instant instant() { return now; }
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
    }
}
