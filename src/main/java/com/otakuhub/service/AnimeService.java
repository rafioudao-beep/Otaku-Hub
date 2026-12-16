package com.otakuhub.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.otakuhub.model.Anime;
import com.otakuhub.model.AiringInfo;
import com.otakuhub.model.AnimeDetails;
import com.otakuhub.model.AnimePage;
import com.otakuhub.model.FeaturedAnime;
import com.otakuhub.util.NewEpisode;
import com.otakuhub.model.HomeSections;
import com.otakuhub.service.AnimeApiException.Reason;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Client for the AniList GraphQL API (https://docs.anilist.co).
 * Methods block: call them from a background task, never from the JavaFX thread.
 */
public class AnimeService {

    private static final System.Logger LOGGER = System.getLogger(AnimeService.class.getName());

    private static final String API_URL = "https://graphql.anilist.co";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build();

    // GraphQL documents, stored in src/main/resources/com/otakuhub/graphql
    private static final String HOME_QUERY = loadQuery("home.graphql");
    private static final String GENRE_QUERY = loadQuery("genre.graphql");
    private static final String DETAILS_QUERY = loadQuery("details.graphql");
    private static final String BROWSE_QUERY = loadQuery("browse.graphql");
    private static final String AIRING_QUERY = loadQuery("airing.graphql");
    private static final int AIRING_PAGE_SIZE = 50;

    private static final int BROWSE_PAGE_SIZE = 24;
    private static final int SUGGESTION_COUNT = 6;

    // Retry policy for transient failures (network errors, HTTP 429 and 5xx)
    private static final int MAX_ATTEMPTS = 3;
    private static final long BASE_BACKOFF_MILLIS = 1_000;
    private static final long MAX_RETRY_AFTER_MILLIS = 10_000;

    // AniList allows 90 requests per minute (30 while degraded): keep requests spaced out
    private static final long MIN_REQUEST_INTERVAL_MILLIS = 2_000;
    private static final Object THROTTLE_LOCK = new Object();
    private static long lastRequestAtMillis = 0;

    // Shared by every AnimeService instance (one is created per details page)
    private static final Map<Integer, AnimeDetails> animeDetailsCache = new ConcurrentHashMap<>();


    // Public API

    /** Trending, classic and beginner-friendly anime for the home page, in one request. */
    public HomeSections getHomeSections() throws IOException {

        JsonObject data = query("home", HOME_QUERY, new JsonObject());

        return new HomeSections(
                parseFeatured(data),
                parseMediaList(data, "trending"),
                parseMediaList(data, "classics"),
                parseMediaList(data, "newToAnime"));
    }

    /** Most popular anime of a genre, by its AniList name (e.g. "Action", "Slice of Life"). */
    public List<Anime> getAnimeByGenre(String genre) throws IOException {

        JsonObject variables = new JsonObject();
        variables.addProperty("genre", genre);

        return parseMediaList(query("genre " + genre, GENRE_QUERY, variables), "Page");
    }

    /** One page (24 anime) of the anime matching the filters; pages start at 1. */
    public AnimePage browse(BrowseQuery browseQuery, int page) throws IOException {

        JsonObject data = query("browse page " + page, BROWSE_QUERY,
                browseQuery.toVariables(page, BROWSE_PAGE_SIZE));

        return new AnimePage(parseMediaList(data, "Page"), page, hasNextPage(data));
    }

    /** The few anime whose title best matches the text, for the search suggestions. */
    public List<Anime> suggest(String text) throws IOException {

        BrowseQuery suggestionQuery = BrowseQuery.empty().withSearch(text).withSort("SEARCH_MATCH");

        return parseMediaList(query("suggestions", BROWSE_QUERY,
                suggestionQuery.toVariables(1, SUGGESTION_COUNT)), "Page");
    }

    /** Full details of an anime (characters, related, links…), by its AniList id. Results are cached. */
    public AnimeDetails getAnimeDetails(int id) throws IOException {

        AnimeDetails cached = animeDetailsCache.get(id);
        if (cached != null) {
            return cached;
        }

        JsonObject variables = new JsonObject();
        variables.addProperty("id", id);

        String label = "details " + id;
        JsonObject data = query(label, DETAILS_QUERY, variables);

        try {
            AnimeDetails details = DetailsParser.parse(data.getAsJsonObject("Media"));
            animeDetailsCache.put(id, details);
            return details;

        } catch (RuntimeException e) {
            throw new AnimeApiException(Reason.INVALID_RESPONSE, "Malformed " + label, e);
        }
    }


    // GraphQL transport

    // Send a GraphQL query and return its "data" object, retrying transient failures
    private JsonObject query(String label, String query, JsonObject variables) throws IOException {

        JsonObject payload = new JsonObject();
        payload.addProperty("query", query);
        payload.add("variables", variables);

        Request request = new Request.Builder()
                .url(API_URL)
                .header("Accept", "application/json")
                .post(RequestBody.create(payload.toString(), JSON))
                .build();

        AnimeApiException lastError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            long waitBeforeRetryMillis = BASE_BACKOFF_MILLIS * attempt;

            throttle();

            try (Response response = client.newCall(request).execute()) {

                int code = response.code();

                if (response.isSuccessful()) {
                    return extractData(parseBody(response.body(), label), label);
                }

                if (code == 429) {
                    lastError = new AnimeApiException(Reason.RATE_LIMITED, "HTTP 429 for " + label);
                    waitBeforeRetryMillis = retryAfterMillis(response, waitBeforeRetryMillis);
                } else if (code >= 500) {
                    lastError = new AnimeApiException(Reason.SERVER_ERROR, "HTTP " + code + " for " + label);
                } else {
                    throw new AnimeApiException(Reason.CLIENT_ERROR,
                            "HTTP " + code + " for " + label + ": " + errorMessages(response.body()));
                }

            } catch (AnimeApiException e) {
                throw e;
            } catch (IOException e) {
                // The task was cancelled: stop instead of retrying
                if (Thread.currentThread().isInterrupted()) {
                    throw e;
                }
                lastError = new AnimeApiException(Reason.NETWORK, "Request failed for " + label, e);
            }

            if (attempt < MAX_ATTEMPTS) {
                LOGGER.log(System.Logger.Level.INFO, "Attempt {0}/{1} failed for {2}, retrying in {3} ms",
                        attempt, MAX_ATTEMPTS, label, waitBeforeRetryMillis);
                sleep(waitBeforeRetryMillis);
            }
        }

        throw lastError;
    }

    private JsonObject parseBody(ResponseBody body, String label) throws IOException {

        if (body == null) {
            throw new AnimeApiException(Reason.INVALID_RESPONSE, "Empty response body for " + label);
        }

        try {
            return JsonParser.parseString(body.string()).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new AnimeApiException(Reason.INVALID_RESPONSE, "Malformed JSON for " + label, e);
        }
    }

    // GraphQL reports query errors in an "errors" array, sometimes with HTTP 200
    private JsonObject extractData(JsonObject root, String label) throws AnimeApiException {

        JsonElement data = root.get("data");

        if (data == null || !data.isJsonObject()) {
            throw new AnimeApiException(Reason.INVALID_RESPONSE,
                    "No data for " + label + ": " + root.get("errors"));
        }

        if (root.has("errors")) {
            LOGGER.log(System.Logger.Level.WARNING, "Partial errors for {0}: {1}", label, root.get("errors"));
        }

        return data.getAsJsonObject();
    }

    // Best-effort summary of a GraphQL error body, for logs
    private String errorMessages(ResponseBody body) {
        try {
            return body == null ? "" : String.valueOf(JsonParser.parseString(body.string()).getAsJsonObject().get("errors"));
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    // Honor the Retry-After header (in seconds) when the API sends one
    private long retryAfterMillis(Response response, long defaultMillis) {

        String header = response.header("Retry-After");

        if (header == null) {
            return defaultMillis;
        }

        try {
            long millis = Long.parseLong(header.trim()) * 1_000;
            return Math.max(0, Math.min(millis, MAX_RETRY_AFTER_MILLIS));
        } catch (NumberFormatException e) {
            return defaultMillis;
        }
    }

    // Wait so that two requests are at least MIN_REQUEST_INTERVAL_MILLIS apart
    private static void throttle() throws InterruptedIOException {

        synchronized (THROTTLE_LOCK) {

            // A cancelled request (newer text or filters) gives its turn away without being sent
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedIOException("Request cancelled before it was sent");
            }

            long waitMillis = lastRequestAtMillis + MIN_REQUEST_INTERVAL_MILLIS - System.currentTimeMillis();

            if (waitMillis > 0) {
                sleep(waitMillis);
            }

            lastRequestAtMillis = System.currentTimeMillis();
        }
    }

    private static void sleep(long millis) throws InterruptedIOException {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted while waiting for the AniList API");
        }
    }

    private static String loadQuery(String fileName) {

        String path = "/com/otakuhub/graphql/" + fileName;

        try (InputStream in = AnimeService.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing GraphQL resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read GraphQL resource " + path, e);
        }
    }


    // Parsing

    // Parse data.<pageKey>.media into Anime cards
    private List<Anime> parseMediaList(JsonObject data, String pageKey) throws AnimeApiException {

        JsonElement page = data.get(pageKey);

        if (page == null || !page.isJsonObject() || !page.getAsJsonObject().has("media")) {
            throw new AnimeApiException(Reason.INVALID_RESPONSE, "Missing list " + pageKey);
        }

        JsonArray mediaList = page.getAsJsonObject().getAsJsonArray("media");
        List<Anime> animeList = new ArrayList<>();

        for (JsonElement element : mediaList) {

            // Skip a malformed entry instead of failing the whole list
            try {
                JsonObject media = element.getAsJsonObject();

                int id = media.get("id").getAsInt();
                String image = media.getAsJsonObject("coverImage").get("large").getAsString();

                Anime anime = new Anime(id, getTitle(media), image, getScore(media));

                // Only the browse query asks for these; the card hides what is missing
                if (!isMissing(media, "format")) {
                    anime.setType(formatEnum(media.get("format").getAsString(), null));
                }
                if (!isMissing(media, "seasonYear")) {
                    anime.setYear(String.valueOf(media.get("seasonYear").getAsInt()));
                }

                animeList.add(anime);

            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Skipping malformed anime entry in " + pageKey, e);
            }
        }

        return animeList;
    }

    /** Total and aired episodes of the given anime, by id; one request per 50 ids. */
    public Map<Integer, AiringInfo> getAiringInfo(List<Integer> ids) throws IOException {

        Map<Integer, AiringInfo> result = new HashMap<>();

        for (int from = 0; from < ids.size(); from += AIRING_PAGE_SIZE) {
            List<Integer> chunk = ids.subList(from, Math.min(from + AIRING_PAGE_SIZE, ids.size()));

            JsonArray idArray = new JsonArray();
            chunk.forEach(idArray::add);
            JsonObject variables = new JsonObject();
            variables.add("ids", idArray);

            String label = "airing " + chunk.size();
            JsonObject data = query(label, AIRING_QUERY, variables);

            try {
                for (JsonElement element : data.getAsJsonObject("Page").getAsJsonArray("media")) {
                    JsonObject media = element.getAsJsonObject();
                    int total = getInt(media, "episodes", 0);
                    Integer next = isMissing(media, "nextAiringEpisode") ? null
                            : media.getAsJsonObject("nextAiringEpisode").get("episode").getAsInt();
                    result.put(media.get("id").getAsInt(), new AiringInfo(total,
                            NewEpisode.airedEpisodes(next, getString(media, "status", null), total)));
                }
            } catch (RuntimeException e) {
                throw new AnimeApiException(Reason.INVALID_RESPONSE, "Malformed " + label, e);
            }
        }

        return result;
    }

    private static final int FEATURED_COUNT = 5;

    // Banner entries: trending anime with a banner image; a broken entry is skipped, never fatal
    private static List<FeaturedAnime> parseFeatured(JsonObject data) {

        List<FeaturedAnime> featured = new ArrayList<>();
        JsonElement page = data.get("featured");

        if (page == null || !page.isJsonObject() || isMissing(page.getAsJsonObject(), "media")) {
            return featured;
        }

        for (JsonElement element : page.getAsJsonObject().getAsJsonArray("media")) {
            if (featured.size() == FEATURED_COUNT) {
                break;
            }
            try {
                JsonObject media = element.getAsJsonObject();
                String banner = getString(media, "bannerImage", null);
                if (banner == null) {
                    continue;
                }

                List<String> genres = new ArrayList<>();
                if (!isMissing(media, "genres")) {
                    media.getAsJsonArray("genres").forEach(genre -> genres.add(genre.getAsString()));
                }

                Anime anime = new Anime(media.get("id").getAsInt(), getTitle(media),
                        media.getAsJsonObject("coverImage").get("large").getAsString(), getScore(media));

                featured.add(new FeaturedAnime(anime, banner, genres, getString(media, "description", "")));

            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Skipping malformed banner entry", e);
            }
        }

        return featured;
    }

    private static boolean hasNextPage(JsonObject data) {

        JsonObject page = data.getAsJsonObject("Page");
        JsonElement pageInfo = page.get("pageInfo");

        return pageInfo != null && pageInfo.isJsonObject()
                && getBoolean(pageInfo.getAsJsonObject(), "hasNextPage");
    }

    private static boolean getBoolean(JsonObject obj, String key) {
        return !isMissing(obj, key) && obj.get(key).getAsBoolean();
    }

    // English title when there is one (romaji titles can be very long), else romaji
    static String getTitle(JsonObject media) {

        JsonObject title = media.getAsJsonObject("title");
        String english = getString(title, "english", null);

        return english != null ? english : getString(title, "romaji", "Untitled");
    }

    // AniList scores are out of 100; the app shows them out of 10
    static double getScore(JsonObject media) {
        return getInt(media, "averageScore", 0) / 10.0;
    }

    // RELEASING -> "Releasing", TV_SHORT -> "TV Short"
    static String formatEnum(String value, String defaultValue) {

        if (value == null || value.isEmpty()) {
            return defaultValue;
        }

        if (value.equals("TV") || value.equals("OVA") || value.equals("ONA")) {
            return value;
        }

        StringBuilder result = new StringBuilder();

        for (String word : value.split("_")) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(word.equals("TV") ? "TV"
                    : word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT));
        }

        return result.toString();
    }


    // Null-safe JSON accessors

    static boolean isMissing(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        return value == null || value.isJsonNull();
    }

    static String getString(JsonObject obj, String key, String defaultValue) {
        return isMissing(obj, key) ? defaultValue : obj.get(key).getAsString();
    }

    static int getInt(JsonObject obj, String key, int defaultValue) {
        return isMissing(obj, key) ? defaultValue : obj.get(key).getAsInt();
    }

}
