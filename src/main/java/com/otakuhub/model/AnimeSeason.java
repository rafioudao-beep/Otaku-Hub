package com.otakuhub.model;

/** Airing season, named as AniList names it (MediaSeason). */
public enum AnimeSeason {
    WINTER, SPRING, SUMMER, FALL;

    public String label() {
        String name = name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
