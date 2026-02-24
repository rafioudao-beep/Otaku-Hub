package com.otakuhub.controller;

import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

public class HomeController {

    @FXML private StackPane stackContainer;

    public void initialize() {
        showHomeContent();
    }


    // Method to load and display the HomeContent view
    public void showHomeContent() {
        
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/HomeContent.fxml"));

            Parent view = loader.load();

            HomeContentController controller = loader.getController();
            controller.setHomeController(this);

            stackContainer.getChildren().setAll(view);
        } 
        catch (IOException e) {
            e.printStackTrace();
        }

    }


    public StackPane getStackContainer() {
        return stackContainer;
    }

    

    // public void showAnimeDetails(Anime anime) {

    //     FXMLLoader loader = new FXMLLoader(
    //         getClass().getResource("/com/otakuhub/view/AnimeDetails.fxml"));

    //     Parent view = loader.load();

    //     AnimeDetailsController controller = loader.getController();
    //     controller.setAnime(anime);
    //     controller.setHomeController(this);

    //     stackContainer.getChildren().setAll(view);

    // }
    
}
