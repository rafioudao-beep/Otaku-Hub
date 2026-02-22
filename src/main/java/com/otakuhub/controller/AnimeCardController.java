package com.otakuhub.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

public class AnimeCardController {
    
    @FXML private StackPane imageContainer;
    @FXML private ImageView imageView;
    @FXML private Label scoreLabel;
    @FXML private Label titleLabel;

    public void setAnimeData(String title, String imageUrl, double score) {
        titleLabel.setText(title);
        scoreLabel.setText("⭐ " + String.valueOf(score));
        imageView.setImage(new Image(imageUrl, true));
    }

}
