package com.otakuhub.service;

import static com.otakuhub.service.AnimeService.formatEnum;
import static com.otakuhub.service.AnimeService.getInt;
import static com.otakuhub.service.AnimeService.getScore;
import static com.otakuhub.service.AnimeService.getString;
import static com.otakuhub.service.AnimeService.getTitle;
import static com.otakuhub.service.AnimeService.isMissing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.otakuhub.model.Anime;
import com.otakuhub.model.AnimeDetails;
import com.otakuhub.model.AnimeDetails.CharacterRole;
import com.otakuhub.model.AnimeDetails.ExternalLink;
import com.otakuhub.model.AnimeDetails.NextEpisode;
import com.otakuhub.model.AnimeDetails.RelatedAnime;
import com.otakuhub.util.LinkOpener;

/** Reads the details.graphql answer (data.Media) into AnimeDetails. Optional blocks may be null. */
final class DetailsParser {

    // Order of the Related row; other relation types (adaptation, character…) are left out
    private static final List<String> RELATION_ORDER = List.of(
            "PREQUEL", "SEQUEL", "PARENT", "SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "OTHER");

    private DetailsParser() {
    }

    static AnimeDetails parse(JsonObject media) {
        return new AnimeDetails(
                parseAnime(media),
                getString(media, "bannerImage", null),
                parseNextEpisode(media),
                parseCharacters(media),
                parseRelated(media),
                parseRecommendations(media),
                parseTrailer(media),
                parseStreamingLinks(media));
    }

    private static Anime parseAnime(JsonObject media) {

        int id = media.get("id").getAsInt();
        String type = formatEnum(getString(media, "format", null), "Unknown");
        String status = formatEnum(getString(media, "status", null), "Unknown");
        int episodes = getInt(media, "episodes", 0);
        String synopsis = getString(media, "description", "");

        String year = getString(media, "seasonYear", null);
        if (year == null && !isMissing(media, "startDate")) {
            year = getString(media.getAsJsonObject("startDate"), "year", null);
        }

        List<String> studios = new ArrayList<>();
        if (!isMissing(media, "studios")) {
            for (JsonElement node : media.getAsJsonObject("studios").getAsJsonArray("nodes")) {
                studios.add(node.getAsJsonObject().get("name").getAsString());
            }
        }

        List<String> genres = new ArrayList<>();
        if (!isMissing(media, "genres")) {
            for (JsonElement genre : media.getAsJsonArray("genres")) {
                genres.add(genre.getAsString());
            }
        }

        JsonObject cover = media.getAsJsonObject("coverImage");
        String image = getString(cover, "extraLarge", getString(cover, "large", null));

        return new Anime(id, getTitle(media), image, getScore(media),
                type, status, studios, episodes, year == null ? "Unknown" : year, genres, synopsis);
    }

    private static NextEpisode parseNextEpisode(JsonObject media) {
        if (isMissing(media, "nextAiringEpisode")) {
            return null;
        }
        JsonObject next = media.getAsJsonObject("nextAiringEpisode");
        return new NextEpisode(next.get("episode").getAsInt(), next.get("airingAt").getAsLong());
    }

    private static List<CharacterRole> parseCharacters(JsonObject media) {

        List<CharacterRole> characters = new ArrayList<>();

        for (JsonObject edge : objects(media, "characters", "edges")) {
            JsonObject node = edge.getAsJsonObject("node");
            if (node == null) {
                continue;
            }

            String voiceActor = null;
            JsonArray actors = isMissing(edge, "voiceActors") ? new JsonArray() : edge.getAsJsonArray("voiceActors");
            if (!actors.isEmpty()) {
                voiceActor = getString(actors.get(0).getAsJsonObject().getAsJsonObject("name"), "full", null);
            }

            String image = isMissing(node, "image") ? null : getString(node.getAsJsonObject("image"), "medium", null);

            characters.add(new CharacterRole(
                    getString(node.getAsJsonObject("name"), "full", "Unknown"),
                    image,
                    formatEnum(getString(edge, "role", null), ""),
                    voiceActor));
        }

        return characters;
    }

    private static List<RelatedAnime> parseRelated(JsonObject media) {

        List<RelatedAnime> related = new ArrayList<>();

        for (JsonObject edge : objects(media, "relations", "edges")) {
            String relation = getString(edge, "relationType", null);
            JsonObject node = edge.getAsJsonObject("node");

            // Manga, novels and music clips are not anime the user can open here
            if (node == null || !RELATION_ORDER.contains(relation)
                    || !"ANIME".equals(getString(node, "type", null))
                    || "MUSIC".equals(getString(node, "format", null))) {
                continue;
            }

            Anime anime = card(node);
            if (anime != null) {
                related.add(new RelatedAnime(anime, formatEnum(relation, "").replace("Story", "story")
                        .replace("Off", "off")));
            }
        }

        // Stable sort: same relation keeps AniList's order
        related.sort(Comparator.comparingInt(item -> RELATION_ORDER.indexOf(relationKey(item.relation()))));
        return related;
    }

    // "Side story" back to "SIDE_STORY", to sort by RELATION_ORDER
    private static String relationKey(String label) {
        return label.toUpperCase().replace(' ', '_').replace('-', '_');
    }

    private static List<Anime> parseRecommendations(JsonObject media) {

        List<Anime> recommendations = new ArrayList<>();

        for (JsonObject node : objects(media, "recommendations", "nodes")) {
            if (isMissing(node, "mediaRecommendation")) {
                continue;
            }
            Anime anime = card(node.getAsJsonObject("mediaRecommendation"));
            if (anime != null) {
                recommendations.add(anime);
            }
        }

        return recommendations;
    }

    private static String parseTrailer(JsonObject media) {

        if (isMissing(media, "trailer")) {
            return null;
        }

        JsonObject trailer = media.getAsJsonObject("trailer");
        String site = getString(trailer, "site", "");
        String id = getString(trailer, "id", null);

        if (id == null || !id.matches("[A-Za-z0-9_-]+")) {
            return null;
        }

        return switch (site) {
            case "youtube" -> "https://www.youtube.com/watch?v=" + id;
            case "dailymotion" -> "https://www.dailymotion.com/video/" + id;
            default -> null;
        };
    }

    private static List<ExternalLink> parseStreamingLinks(JsonObject media) {

        List<ExternalLink> links = new ArrayList<>();

        if (isMissing(media, "externalLinks")) {
            return links;
        }

        for (JsonElement element : media.getAsJsonArray("externalLinks")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject link = element.getAsJsonObject();
            String url = getString(link, "url", null);

            if ("STREAMING".equals(getString(link, "type", null)) && LinkOpener.isSafe(url)) {
                links.add(new ExternalLink(getString(link, "site", "Watch"), url));
            }
        }

        return links;
    }

    // A small card (id, title, cover, score), or null if the entry is malformed
    private static Anime card(JsonObject media) {
        try {
            String image = media.getAsJsonObject("coverImage").get("large").getAsString();
            return new Anime(media.get("id").getAsInt(), getTitle(media), image, getScore(media));
        } catch (RuntimeException e) {
            return null;
        }
    }

    // The objects of media.<block>.<list>, skipping nulls; empty when the block is missing
    private static List<JsonObject> objects(JsonObject media, String block, String list) {

        List<JsonObject> result = new ArrayList<>();

        if (isMissing(media, block) || isMissing(media.getAsJsonObject(block), list)) {
            return result;
        }

        for (JsonElement element : media.getAsJsonObject(block).getAsJsonArray(list)) {
            if (element != null && element.isJsonObject()) {
                result.add(element.getAsJsonObject());
            }
        }

        return result;
    }
}
