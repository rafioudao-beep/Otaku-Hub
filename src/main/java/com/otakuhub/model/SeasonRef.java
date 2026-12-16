package com.otakuhub.model;

import java.time.LocalDate;

/** One airing season of one year, e.g. Fall 2026. */
public record SeasonRef(AnimeSeason season, int year) {

    // Japanese TV seasons follow the quarters: Winter starts in January, Fall in October
    public static SeasonRef of(LocalDate date) {
        int quarter = (date.getMonthValue() - 1) / 3;
        return new SeasonRef(AnimeSeason.values()[quarter], date.getYear());
    }

    public SeasonRef next() {
        return season == AnimeSeason.FALL
                ? new SeasonRef(AnimeSeason.WINTER, year + 1)
                : new SeasonRef(AnimeSeason.values()[season.ordinal() + 1], year);
    }

    public SeasonRef previous() {
        return season == AnimeSeason.WINTER
                ? new SeasonRef(AnimeSeason.FALL, year - 1)
                : new SeasonRef(AnimeSeason.values()[season.ordinal() - 1], year);
    }

    public String label() {
        return season.label() + " " + year;
    }
}
