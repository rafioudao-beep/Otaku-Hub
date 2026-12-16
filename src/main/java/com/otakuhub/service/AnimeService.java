package com.otakuhub.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.otakuhub.model.Anime;
import com.otakuhub.service.JikanApiException.Reason;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Client for the Jikan v4 API. Methods block: call them from a background task, never from the JavaFX thread.
 */
public class AnimeService {

    private static final System.Logger LOGGER = System.getLogger(AnimeService.class.getName());

    private static final String BASE_URL = "https://api.jikan.moe/v4/";

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build();

    // Retry policy for transient failures (network errors, HTTP 429 and 5xx)
    private static final int MAX_ATTEMPTS = 3;
    private static final long BASE_BACKOFF_MILLIS = 1_000;
    private static final long MAX_RETRY_AFTER_MILLIS = 10_000;

    // Jikan allows about 3 requests per second: keep requests spaced out
    private static final long MIN_REQUEST_INTERVAL_MILLIS = 400;
    private static final Object THROTTLE_LOCK = new Object();
    private static long lastRequestAtMillis = 0;

    // Shared by every AnimeService instance (one is created per details page)
    private static final Map<Integer, Anime> animeDetailsCache = new ConcurrentHashMap<>();


    // Fetch an endpoint and return its JSON root, retrying transient failures
    private JsonObject fetchJson(String endpoint) throws IOException {

        Request request = new Request.Builder()
                .url(BASE_URL + endpoint)
                .build();

        JikanApiException lastError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            long waitBeforeRetryMillis = BASE_BACKOFF_MILLIS * attempt;

            throttle();

            try (Response response = client.newCall(request).execute()) {

                int code = response.code();

                if (response.isSuccessful()) {
                    return parseBody(response.body(), endpoint);
                }

                if (code == 429) {
                    lastError = new JikanApiException(Reason.RATE_LIMITED, "HTTP 429 for " + endpoint);
                    waitBeforeRetryMillis = retryAfterMillis(response, waitBeforeRetryMillis);
                } else if (code >= 500) {
                    lastError = new JikanApiException(Reason.SERVER_ERROR, "HTTP " + code + " for " + endpoint);
                } else {
                    throw new JikanApiException(Reason.CLIENT_ERROR, "HTTP " + code + " for " + endpoint);
                }

            } catch (JikanApiException e) {
                throw e;
            } catch (IOException e) {
                // The task was cancelled: stop instead of retrying
                if (Thread.currentThread().isInterrupted()) {
                    throw e;
                }
                lastError = new JikanApiException(Reason.NETWORK, "Request failed for " + endpoint, e);
            }

            if (attempt < MAX_ATTEMPTS) {
                LOGGER.log(System.Logger.Level.INFO, "Attempt {0}/{1} failed for {2}, retrying in {3} ms",
                        attempt, MAX_ATTEMPTS, endpoint, waitBeforeRetryMillis);
                sleep(waitBeforeRetryMillis);
            }
        }

        throw lastError;
    }

    private JsonObject parseBody(ResponseBody body, String endpoint) throws IOException {

        if (body == null) {
            throw new JikanApiException(Reason.INVALID_RESPONSE, "Empty response body for " + endpoint);
        }

        try {
            return JsonParser.parseString(body.string()).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new JikanApiException(Reason.INVALID_RESPONSE, "Malformed JSON for " + endpoint, e);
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
            throw new InterruptedIOException("Interrupted while waiting for the Jikan API");
        }
    }


    // Return the "data" member of a response, or fail with INVALID_RESPONSE
    private JsonElement getData(JsonObject root, String endpoint) throws JikanApiException {

        JsonElement data = root.get("data");

        if (data == null || data.isJsonNull()) {
            throw new JikanApiException(Reason.INVALID_RESPONSE, "Missing data for " + endpoint);
        }

        return data;
    }

    // Helper method to parse JSON data into Anime objects
    private List<Anime> fetchAnimeList(String endpoint) throws IOException {

        JsonElement data = getData(fetchJson(endpoint), endpoint);

        if (!data.isJsonArray()) {
            throw new JikanApiException(Reason.INVALID_RESPONSE, "Expected a list for " + endpoint);
        }

        List<Anime> animeList = new ArrayList<>();

        for (JsonElement element : data.getAsJsonArray()) {

            // Skip a malformed entry instead of failing the whole list
            try {
                JsonObject obj = element.getAsJsonObject();

                int id = obj.get("mal_id").getAsInt();
                String title = obj.get("title").getAsString();
                double score = getDouble(obj, "score", 0.0);
                String image = obj
                        .getAsJsonObject("images")
                        .getAsJsonObject("jpg")
                        .get("image_url").getAsString();

                animeList.add(new Anime(id, title, image, score));

            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Skipping malformed anime entry from " + endpoint, e);
            }
        }

        return animeList;
    }


    // Method to get anime by genre (Example: Action, Comedy, etc.)
    public List<Anime> getAnimeByGenre(String genreId) throws IOException {

        return fetchAnimeList("anime?genres=" + genreId + "&order_by=popularity&sort=asc");

    }

    // Method to get reccomended anime
    public List<Anime> getRecommendedAnime() throws IOException {

        return fetchAnimeList("top/anime?order_by=members&sort=asc&min_score=7.5&max_episodes=35&sfw=true&page=3");

    }


    // Method to get trending anime
    public List<Anime> getTrendingAnime() throws IOException {

        return fetchAnimeList("anime?order_by=popularity&sort=asc&start_date=2023-01-01");

    }

    // Method to get top anime (Classics)
    public List<Anime> getTopAnime() throws IOException {

        return fetchAnimeList("anime?order_by=members&sort=desc&start_date=2000-01-01&end_date=2016-12-31");

    }


    // Method to get anime details by ID
    public Anime getAnimeDetails(int id) throws IOException {

        // Check cache first
        Anime cached = animeDetailsCache.get(id);

        if (cached != null) {
            return cached;
        }

        // If not in cache, fetch from API and cache it
        String endpoint = "anime/" + id;
        JsonElement data = getData(fetchJson(endpoint), endpoint);

        try {
            JsonObject obj = data.getAsJsonObject();

            String title = obj.get("title").getAsString();
            double score = getDouble(obj, "score", 0.0);
            String image = obj
                    .getAsJsonObject("images")
                    .getAsJsonObject("jpg")
                    .get("large_image_url").getAsString();

            String type = getString(obj, "type", "Unknown");
            String status = getString(obj, "status", "Unknown");
            int episodes = getInt(obj, "episodes", 0);
            String year = getString(obj, "year", "Unknown");
            String synopsis = getString(obj, "synopsis", "");

            List<String> studios = getNames(obj, "studios");
            List<String> genres = getNames(obj, "genres");

            Anime details = new Anime(id, title, image, score, type, status, studios, episodes, year, genres, synopsis);
            animeDetailsCache.put(id, details);

            return details;

        } catch (RuntimeException e) {
            throw new JikanApiException(Reason.INVALID_RESPONSE, "Malformed details for " + endpoint, e);
        }
    }


    // Null-safe JSON accessors

    private static boolean isMissing(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        return value == null || value.isJsonNull();
    }

    private static String getString(JsonObject obj, String key, String defaultValue) {
        return isMissing(obj, key) ? defaultValue : obj.get(key).getAsString();
    }

    private static double getDouble(JsonObject obj, String key, double defaultValue) {
        return isMissing(obj, key) ? defaultValue : obj.get(key).getAsDouble();
    }

    private static int getInt(JsonObject obj, String key, int defaultValue) {
        return isMissing(obj, key) ? defaultValue : obj.get(key).getAsInt();
    }

    private static List<String> getNames(JsonObject obj, String key) {

        List<String> names = new ArrayList<>();

        if (isMissing(obj, key) || !obj.get(key).isJsonArray()) {
            return names;
        }

        JsonArray array = obj.getAsJsonArray(key);

        for (JsonElement element : array) {
            names.add(element.getAsJsonObject().get("name").getAsString());
        }

        return names;
    }

}
