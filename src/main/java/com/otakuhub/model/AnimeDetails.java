package com.otakuhub.model;

import java.util.List;

/** Everything the details page shows about one anime. Optional parts are null or empty. */
public record AnimeDetails(
        Anime anime,
        String bannerUrl,
        NextEpisode nextEpisode,
        List<CharacterRole> characters,
        List<RelatedAnime> related,
        List<Anime> recommendations,
        String trailerUrl,
        List<ExternalLink> streamingLinks) {

    public AnimeDetails {
        characters = List.copyOf(characters);
        related = List.copyOf(related);
        recommendations = List.copyOf(recommendations);
        streamingLinks = List.copyOf(streamingLinks);
    }

    /** Next episode of an airing anime; airingAt is in epoch seconds. */
    public record NextEpisode(int episode, long airingAt) {
    }

    /** A character with its role ("Main", "Supporting") and Japanese voice actor (may be null). */
    public record CharacterRole(String name, String imageUrl, String role, String voiceActor) {
    }

    /** Another anime linked to this one, with the link shown on its card ("Sequel"). */
    public record RelatedAnime(Anime anime, String relation) {
    }

    /** A streaming site and its https link. */
    public record ExternalLink(String site, String url) {
    }
}
