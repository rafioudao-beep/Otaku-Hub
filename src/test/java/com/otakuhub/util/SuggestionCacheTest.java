package com.otakuhub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.otakuhub.model.Anime;

class SuggestionCacheTest {

    private static final List<Anime> RESULT = List.of(new Anime(1, "Frieren", "url", 9.0));

    @Test
    void normalizesKeys() {
        SuggestionCache cache = new SuggestionCache();
        cache.put("  Frieren ", RESULT);

        assertEquals(RESULT, cache.get("frieren").orElseThrow());
    }

    @Test
    void evictsLeastRecentlyUsed() {
        SuggestionCache cache = new SuggestionCache();
        cache.put("first", RESULT);
        cache.put("second", RESULT);
        cache.get("first");

        for (int i = 0; i < SuggestionCache.MAX_ENTRIES - 1; i++) {
            cache.put("query " + i, RESULT);
        }

        assertTrue(cache.get("first").isPresent());
        assertFalse(cache.get("second").isPresent());
    }
}
