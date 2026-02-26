package com.otakuhub.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.otakuhub.model.Anime;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
public class AnimeService {

    private static final OkHttpClient client = new OkHttpClient();
    private static final String BASE_URL = "https://api.jikan.moe/v4/";

    private final Map<Integer, Anime> animeDetailsCache = new HashMap<>();

    // Helper method to fetch data from the API
    private JsonArray fetchData(String endpoint) throws IOException {

        Request request = new Request.Builder()
                .url(BASE_URL + endpoint)
                .build();


        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                    throw new IOException("HTTP error: " + response);
                }

            // Get the response body
            ResponseBody body = response.body();

            if (body == null) {
                throw new IOException("Empty response body");
            }

            String json = body.string();

            // Parse the JSON response
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            JsonArray data = root.getAsJsonArray("data");

            return data;

        }

    }

    // Helper method to parse JSON data into Anime objects
    private List<Anime> parseAnimeList(JsonArray data) throws IOException {

        List<Anime> animeList = new ArrayList<>();

        for (JsonElement element : data) {

                JsonObject obj = element.getAsJsonObject();

                int id = obj.get("mal_id").getAsInt();
                String title = obj.get("title").getAsString();
                double score = obj.get("score").isJsonNull() ? 0.0 : obj.get("score").getAsDouble();
                String image = obj
                        .get("images").getAsJsonObject()
                        .get("jpg").getAsJsonObject()
                        .get("image_url").getAsString();
                
                animeList.add(new Anime(id, title, image, score));
            }

        return animeList;
    }

    
    // Method to get anime by genre (Example: Action, Comedy, etc.)
    public List<Anime> getAnimeByGenre(String genreId) throws IOException {

        return parseAnimeList(fetchData("anime?genres=" + genreId + "&order_by=popularity&sort=asc"));

    }

    // Method to get reccomended anime 
    public List<Anime> getRecommendedAnime() throws IOException {

        return parseAnimeList(fetchData("top/anime?order_by=members&sort=asc&min_score=7.5&max_episodes=35&sfw=true&page=3"));

    }


    // Method to get trending anime 
    public List<Anime> getTrendingAnime() throws IOException {

        return parseAnimeList(fetchData("anime?order_by=popularity&sort=asc&start_date=2023-01-01"));

    }

    // Method to get top anime (Classics)
    public List<Anime> getTopAnime() throws IOException {

        return parseAnimeList(fetchData("anime?order_by=members&sort=desc&start_date=2000-01-01&end_date=2016-12-31"));    

    }


    // Method to get anime details by ID
    public Anime getAnimeDetails(int id) throws IOException {

        // Check cache first
        if (animeDetailsCache.containsKey(id)) {
            return animeDetailsCache.get(id);
        }

        // If not in cache, fetch from API and cache it
        Request request = new Request.Builder()
            .url(BASE_URL + "anime/" + id)
            .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP error: " + response);
            }

            ResponseBody body = response.body();
            if (body == null) throw new IOException("Empty response body");

            String json = body.string();
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject obj = root.getAsJsonObject("data");

            String title = obj.get("title").getAsString();
            double score = obj.get("score").isJsonNull() ? 0.0 : obj.get("score").getAsDouble();
            String image = obj
                    .get("images").getAsJsonObject()
                    .get("jpg").getAsJsonObject()
                    .get("large_image_url").getAsString();

            String type = obj.get("type").isJsonNull() ? "Unknown" : obj.get("type").getAsString();
            String status = obj.get("status").isJsonNull() ? "Unknown" : obj.get("status").getAsString();
            int episodes = obj.get("episodes").isJsonNull() ? 0 : obj.get("episodes").getAsInt();
            String year = obj.get("year").isJsonNull() ? "Unknown" : obj.get("year").getAsString();
            String synopsis = obj.get("synopsis").isJsonNull() ? "" : obj.get("synopsis").getAsString();

            List<String> studios = new ArrayList<>();
            for (JsonElement s : obj.getAsJsonArray("studios")) {
                studios.add(s.getAsJsonObject().get("name").getAsString());
            }

            List<String> genres = new ArrayList<>();
            for (JsonElement g : obj.getAsJsonArray("genres")) {
                genres.add(g.getAsJsonObject().get("name").getAsString());
            }

            Anime details = new Anime(id, title, image, score, type, status, studios, episodes, year, genres, synopsis);
            animeDetailsCache.put(id, details);
            
            return details;

        }
    
    }
    
}
    
