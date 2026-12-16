package com.otakuhub.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.otakuhub.model.Anime;

/** Recent suggestion results, so typing back over a word costs no request. Not thread-safe: FX thread only. */
public final class SuggestionCache {

    public static final int MAX_ENTRIES = 50;

    private final Map<String, List<Anime>> entries = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Anime>> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    public Optional<List<Anime>> get(String text) {
        return Optional.ofNullable(entries.get(key(text)));
    }

    public void put(String text, List<Anime> results) {
        entries.put(key(text), List.copyOf(results));
    }

    public static String key(String text) {
        return text.trim().toLowerCase(Locale.ROOT);
    }
}
