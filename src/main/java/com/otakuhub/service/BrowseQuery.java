package com.otakuhub.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.otakuhub.model.AnimeSeason;

/**
 * Filters of a paged anime query (search, Movies, Season pages).
 * Values are AniList enum names ("MOVIE", "RELEASING", "SCORE_DESC"); null or blank means "any".
 */
public record BrowseQuery(String search, String genre, Integer year, AnimeSeason season,
        String format, String status, String sort) {

    public static final String DEFAULT_SORT = "POPULARITY_DESC";

    public static BrowseQuery empty() {
        return new BrowseQuery(null, null, null, null, null, null, null);
    }

    public BrowseQuery withSearch(String value) {
        return new BrowseQuery(value, genre, year, season, format, status, sort);
    }

    public BrowseQuery withGenre(String value) {
        return new BrowseQuery(search, value, year, season, format, status, sort);
    }

    public BrowseQuery withYear(Integer value) {
        return new BrowseQuery(search, genre, value, season, format, status, sort);
    }

    public BrowseQuery withSeason(AnimeSeason value) {
        return new BrowseQuery(search, genre, year, value, format, status, sort);
    }

    public BrowseQuery withFormat(String value) {
        return new BrowseQuery(search, genre, year, season, value, status, sort);
    }

    public BrowseQuery withStatus(String value) {
        return new BrowseQuery(search, genre, year, season, format, value, sort);
    }

    public BrowseQuery withSort(String value) {
        return new BrowseQuery(search, genre, year, season, format, status, value);
    }

    /**
     * Variables for browse.graphql. A filter that is not set is left out entirely:
     * AniList answers format_in: null with a 500 and status: null with an empty list.
     */
    public JsonObject toVariables(int page, int perPage) {

        JsonObject variables = new JsonObject();
        variables.addProperty("page", page);
        variables.addProperty("perPage", perPage);
        variables.add("sort", single(isSet(sort) ? sort : DEFAULT_SORT));

        if (isSet(search)) {
            variables.addProperty("search", search.trim());
        }
        if (isSet(genre)) {
            variables.add("genres", single(genre));
        }
        if (year != null) {
            variables.addProperty("year", year);
        }
        if (season != null) {
            variables.addProperty("season", season.name());
        }
        if (isSet(format)) {
            variables.add("formats", single(format));
        }
        if (isSet(status)) {
            variables.addProperty("status", status);
        }

        return variables;
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }

    private static JsonArray single(String value) {
        JsonArray array = new JsonArray();
        array.add(value);
        return array;
    }
}
