package com.otakuhub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otakuhub.model.AnimeDetails;
import com.otakuhub.model.AnimeDetails.RelatedAnime;

class DetailsParserTest {

    // Real AniList answer for Frieren (id 154587), recorded on 2026-12-16
    private static JsonObject frieren() {
        var in = DetailsParserTest.class.getResourceAsStream("frieren-details.json");
        return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void parsesBasicFields() {
        AnimeDetails details = DetailsParser.parse(frieren());

        assertEquals(154587, details.anime().getId());
        assertEquals("Frieren: Beyond Journey’s End", details.anime().getTitle());
        assertTrue(details.bannerUrl().startsWith("https://"));
    }

    @Test
    void charactersComeMainFirstWithVoiceActor() {
        AnimeDetails details = DetailsParser.parse(frieren());

        assertEquals(8, details.characters().size());
        assertEquals("Frieren", details.characters().get(0).name());
        assertEquals("Main", details.characters().get(0).role());
        assertEquals("Atsumi Tanezaki", details.characters().get(0).voiceActor());
    }

    @Test
    void relatedKeepsAnimeOnlyWithoutMusicSortedByRelation() {
        List<RelatedAnime> related = DetailsParser.parse(frieren()).related();

        assertEquals(List.of("Sequel", "Side story", "Side story"),
                related.stream().map(RelatedAnime::relation).toList());
    }

    @Test
    void recommendationsAndLinks() {
        AnimeDetails details = DetailsParser.parse(frieren());

        assertEquals(6, details.recommendations().size());
        assertEquals("Violet Evergarden", details.recommendations().get(0).getTitle());
        assertEquals("https://www.youtube.com/watch?v=tR8YH0G67Rk", details.trailerUrl());
        assertTrue(details.streamingLinks().stream().anyMatch(link -> link.site().equals("Crunchyroll")));
        assertTrue(details.streamingLinks().stream().noneMatch(link -> link.site().equals("Twitter")));
    }

    @Test
    void finishedAnimeHasNoNextEpisode() {
        assertNull(DetailsParser.parse(frieren()).nextEpisode());
    }

    @Test
    void nextEpisodeIsRead() {
        JsonObject media = frieren();
        JsonObject next = new JsonObject();
        next.addProperty("episode", 12);
        next.addProperty("airingAt", 1_800_000_000L);
        media.add("nextAiringEpisode", next);

        AnimeDetails.NextEpisode episode = DetailsParser.parse(media).nextEpisode();

        assertEquals(12, episode.episode());
        assertEquals(1_800_000_000L, episode.airingAt());
    }

    @Test
    void missingBlocksGiveEmptyValues() {
        JsonObject media = JsonParser.parseString("""
                {"id": 1, "title": {"romaji": "Sparse", "english": null},
                 "coverImage": {"large": "https://img/x.jpg"}, "averageScore": null,
                 "bannerImage": null, "trailer": null, "nextAiringEpisode": null,
                 "externalLinks": [], "characters": {"edges": []},
                 "relations": {"edges": []}, "recommendations": {"nodes": [null]}}
                """).getAsJsonObject();

        AnimeDetails details = DetailsParser.parse(media);

        assertNull(details.bannerUrl());
        assertNull(details.trailerUrl());
        assertTrue(details.characters().isEmpty());
        assertTrue(details.related().isEmpty());
        assertTrue(details.recommendations().isEmpty());
        assertTrue(details.streamingLinks().isEmpty());
    }

    @Test
    void unknownTrailerSiteGivesNoUrl() {
        JsonObject media = frieren();
        media.getAsJsonObject("trailer").addProperty("site", "vimeo");

        assertNull(DetailsParser.parse(media).trailerUrl());
    }
}
