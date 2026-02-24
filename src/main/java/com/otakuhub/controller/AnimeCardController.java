package com.otakuhub.controller;

import java.io.IOException;

import com.otakuhub.model.Anime;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.input.MouseEvent;

public class AnimeCardController {
    
    @FXML private StackPane imageContainer;
    @FXML private ImageView imageView;
    @FXML private Label scoreLabel;
    @FXML private Label titleLabel;


    private HomeController homeController;
    private Anime anime;

    public void setHomeController(HomeController homeController) {
        this.homeController = homeController;
    }


    // public void setAnimeData(String title, String imageUrl, double score) {
    //     titleLabel.setText(title);
    //     scoreLabel.setText("⭐ " + String.valueOf(score));
    //     imageView.setImage(new Image(imageUrl, true));
    // }

    public void setAnimeData(Anime anime, HomeController homeController) {
        this.anime = anime;
        this.homeController = homeController;

        titleLabel.setText(anime.getTitle());
        scoreLabel.setText("⭐ " + anime.getScore());
        imageView.setImage(new Image(anime.getImageUrl(), true));
    }



     @FXML
    private void showAnimeDetails(MouseEvent event) {
        try {
        
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/AnimeDetails.fxml")
            );
            Parent detailsView = loader.load();

            AnimeDetailsController controller = loader.getController();
            controller.setHomeController(homeController);
            controller.setAnime(anime);

            homeController.getStackContainer().getChildren().setAll(detailsView);

        } catch (IOException e) {
            e.printStackTrace();
        }

    }

}
