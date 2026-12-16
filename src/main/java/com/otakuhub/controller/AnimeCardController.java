package com.otakuhub.controller;

import java.io.IOException;


import com.otakuhub.model.Anime;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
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


    private final ColorAdjust colorAdjust = new ColorAdjust();

    @FXML
    public void initialize() {

        colorAdjust.setBrightness(-0.10);
        imageView.setEffect(colorAdjust);

        // hover on
        imageContainer.setOnMouseEntered(e -> {
            colorAdjust.setBrightness(0.10);
            colorAdjust.setContrast(0.1);
        });

        // hover off
        imageContainer.setOnMouseExited(e -> {
            colorAdjust.setBrightness(-0.10);
            colorAdjust.setContrast(0);
        });
    }


    public void setHomeController(HomeController homeController) {
        this.homeController = homeController;
    }

    

    public void setAnimeData(Anime anime, HomeController homeController) {
        this.anime = anime;
        this.homeController = homeController;

        titleLabel.setText(anime.getTitle());
        scoreLabel.setText(String.valueOf(anime.getScore()));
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
