package com.otakuhub.model;

import java.util.List;

/** The home page content (banner and anime rows), loaded together in one request. */
public class HomeSections {

    private final List<FeaturedAnime> featured;
    private final List<Anime> trending;
    private final List<Anime> classics;
    private final List<Anime> newToAnime;

    public HomeSections(List<FeaturedAnime> featured, List<Anime> trending, List<Anime> classics,
            List<Anime> newToAnime) {
        this.featured = List.copyOf(featured);
        this.trending = trending;
        this.classics = classics;
        this.newToAnime = newToAnime;
    }

    /** Up to 5 trending anime with a banner image; may be empty. */
    public List<FeaturedAnime> getFeatured() {
        return featured;
    }

    public List<Anime> getTrending() {
        return trending;
    }

    public List<Anime> getClassics() {
        return classics;
    }

    public List<Anime> getNewToAnime() {
        return newToAnime;
    }
}
