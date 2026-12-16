package com.otakuhub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NewEpisodeTest {

    @Test
    void airingSeriesCountsEpisodesBeforeTheNextOne() {
        assertEquals(11, NewEpisode.airedEpisodes(12, "RELEASING", 0));
    }

    @Test
    void finishedSeriesHasAllEpisodesOut() {
        assertEquals(28, NewEpisode.airedEpisodes(null, "FINISHED", 28));
    }

    @Test
    void unknownWhenNothingTellsUs() {
        assertEquals(-1, NewEpisode.airedEpisodes(null, "RELEASING", 0));
        assertEquals(-1, NewEpisode.airedEpisodes(null, "NOT_YET_RELEASED", 12));
        assertEquals(-1, NewEpisode.airedEpisodes(null, null, 0));
    }

    @Test
    void newOnlyWhenMoreAiredThanWatched() {
        assertTrue(NewEpisode.hasNew(11, 10));
        assertFalse(NewEpisode.hasNew(11, 11));
        assertFalse(NewEpisode.hasNew(-1, 0));
    }
}
