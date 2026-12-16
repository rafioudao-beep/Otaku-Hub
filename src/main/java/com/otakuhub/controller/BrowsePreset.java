package com.otakuhub.controller;

import com.otakuhub.model.SeasonRef;
import com.otakuhub.service.BrowseQuery;

/**
 * What a results page shows: search results, Movies or one airing season.
 * Filters fixed by the preset (format for Movies, season and year for Season) are hidden.
 */
public record BrowsePreset(String title, BrowseQuery baseQuery, boolean hideFormat,
        SeasonRef season, boolean offerRelevance) {

    public static final String RELEVANCE_SORT = "SEARCH_MATCH";

    public static BrowsePreset search(String text) {
        String trimmed = text.trim();
        return new BrowsePreset("Results for “" + trimmed + "”",
                BrowseQuery.empty().withSearch(trimmed).withSort(RELEVANCE_SORT), false, null, true);
    }

    public static BrowsePreset movies() {
        return new BrowsePreset("Movies", BrowseQuery.empty().withFormat("MOVIE"), true, null, false);
    }

    public static BrowsePreset season(SeasonRef season) {
        return new BrowsePreset(season.label(), BrowseQuery.empty(), false, season, false);
    }

    /** A results page with a title and starting filters, e.g. a home row's "See more". */
    public static BrowsePreset custom(String title, BrowseQuery query) {
        return new BrowsePreset(title, query, false, null, false);
    }

    public boolean isSeasonal() {
        return season != null;
    }
}
