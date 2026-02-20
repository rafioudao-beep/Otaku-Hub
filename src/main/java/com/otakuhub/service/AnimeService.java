package com.otakuhub.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

// import com.google.gson.*;
// import okhttp3.*;
import com.otakuhub.model.Anime;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.util.ArrayList;
import java.util.List;
public class AnimeService {

    private static final OkHttpClient client = new OkHttpClient();
    private static final String BASE_URL = "https://api.jikan.moe/v4/";

    public List<Anime> getTopAnime() throws Exception {

        // Build the request
        Request request = new Request.Builder()
                .url(BASE_URL + "top/anime")
                .build();

        List<Anime> animeList = new ArrayList<>();

        // Execute the request and get the response
        try(Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new Exception("HTTP error: " + response);
            }

            // Get the response body
            ResponseBody body = response.body();

            if (body == null) {
                throw new Exception("Empty response body");
            }

            String json = body.string();

            // Parse the JSON response
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            JsonArray data = root.getAsJsonArray("data");

            for (JsonElement element : data) {

                JsonObject obj = element.getAsJsonObject();

                // int malId = obj.get("mal_id").getAsInt();
                String title = obj.get("title").getAsString();
                double score = obj.get("score").getAsDouble();
                String image = obj
                        .get("images").getAsJsonObject()
                        .get("jpg").getAsJsonObject()
                        .get("image_url").getAsString();
                
                animeList.add(new Anime(title, image, score));
            }

        }

        return animeList;

    }
    
}
    
