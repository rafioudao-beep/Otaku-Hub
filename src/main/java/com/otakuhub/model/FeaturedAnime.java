package com.otakuhub.model;

import java.util.List;

/** A trending anime shown in the home banner. */
public record FeaturedAnime(Anime anime, String bannerUrl, List<String> genres, String synopsis) {

    public FeaturedAnime {
        genres = List.copyOf(genres);
    }
}
