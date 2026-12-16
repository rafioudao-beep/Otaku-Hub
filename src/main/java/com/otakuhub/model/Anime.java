package com.otakuhub.model;

import java.util.List;

public class Anime {

    private int id;
    private String title;
    private String imageUrl;
    private double score;

    private String type;
    private String status;
    private List<String> studios;
    private int episodes;
    private String year;
    private List<String> genres;
    private String synopsis;
    

    public Anime() {

    }


    public Anime(int id, String title, String imageUrl, double score) {
        this.id = id;
        this.title = title;
        this.imageUrl = imageUrl;
        this.score = score;
    }
       
    
    public Anime(int id, String title, String imageUrl, double score, String type, 
        String status, List<String> studios, int episodes, String year, List<String> genres, String synopsis)
    {

        this.id = id;
        this.title = title;
        this.imageUrl = imageUrl;
        this.score = score;
        this.type = type;
        this.status = status;
        this.studios = studios;
        this.episodes = episodes;
        this.year = year;
        this.genres = genres;
        this.synopsis = synopsis;

    }

    // Getters
    public String getTitle() {
        return title;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public double getScore() {
        return score;
    }

    public int getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public List<String> getStudios() {
        return studios;
    }

    public int getEpisodes() {
        return episodes;
    }

    public String getYear() {
        return year;
    }

    public List<String> getGenres() {
        return genres;
    }

    public String getSynopsis() {
        return synopsis;
    }


    // Setters
    public void setTitle(String title) {
        this.title = title;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setStudios(List<String> studios) {
        this.studios = studios;
    }

    public void setEpisodes(int episodes) {
        this.episodes = episodes;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
    }
    
}
