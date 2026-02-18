package com.otakuhub.model;

public class Anime {

    private String title;
    private String imageUrl;
    private double score;
    

    public Anime(String title, String imageUrl, double score) {
        this.title = title;
        this.imageUrl = imageUrl;
        this.score = score;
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
    
}
