package com.otakuhub.model;

import java.util.List;

/** The anime rows of the home page, loaded together in one request. */
public class HomeSections {

    private final List<Anime> trending;
    private final List<Anime> classics;
    private final List<Anime> newToAnime;

    public HomeSections(List<Anime> trending, List<Anime> classics, List<Anime> newToAnime) {
        this.trending = trending;
        this.classics = classics;
        this.newToAnime = newToAnime;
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
