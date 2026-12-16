package com.otakuhub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.otakuhub.model.AnimeSeason;

class BrowseQueryTest {

    // AniList answers format_in: null with a 500 and status: null with an empty list
    @Test
    void emptyQueryOmitsEveryFilter() {
        JsonObject variables = BrowseQuery.empty().toVariables(1, 24);

        assertEquals(Set.of("page", "perPage", "sort"), variables.keySet());
        assertEquals(1, variables.get("page").getAsInt());
        assertEquals(24, variables.get("perPage").getAsInt());
        assertEquals("POPULARITY_DESC", variables.getAsJsonArray("sort").get(0).getAsString());
    }

    @Test
    void setFiltersAreSent() {
        JsonObject variables = BrowseQuery.empty()
                .withSearch("frieren")
                .withGenre("Romance")
                .withYear(2026)
                .withSeason(AnimeSeason.FALL)
                .withFormat("MOVIE")
                .withStatus("RELEASING")
                .withSort("SCORE_DESC")
                .toVariables(2, 6);

        assertEquals("frieren", variables.get("search").getAsString());
        assertEquals("Romance", variables.getAsJsonArray("genres").get(0).getAsString());
        assertEquals(2026, variables.get("year").getAsInt());
        assertEquals("FALL", variables.get("season").getAsString());
        assertEquals("MOVIE", variables.getAsJsonArray("formats").get(0).getAsString());
        assertEquals("RELEASING", variables.get("status").getAsString());
        assertEquals("SCORE_DESC", variables.getAsJsonArray("sort").get(0).getAsString());
        assertEquals(2, variables.get("page").getAsInt());
    }

    @Test
    void blankValuesAreOmitted() {
        JsonObject variables = BrowseQuery.empty().withSearch("   ").withGenre("").toVariables(1, 24);

        assertFalse(variables.has("search"));
        assertFalse(variables.has("genres"));
    }

    @Test
    void withersDoNotMutate() {
        BrowseQuery base = BrowseQuery.empty();
        base.withGenre("Action");

        assertNull(base.genre());
    }
}
