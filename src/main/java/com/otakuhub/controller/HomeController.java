package com.otakuhub.controller;

import java.util.List;

import com.otakuhub.model.Anime;
import com.otakuhub.service.AnimeService;

import java.io.IOException;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class HomeController {

    @FXML private HBox genreAnimeContainer;
    @FXML private HBox newToAnimeContainer;
    @FXML private HBox trendingAnimeContainer;
    @FXML private HBox topAnimeContainer;

    public void initialize() {

        loadTopAnime();

    }

    private void loadTopAnime() {

        Task<List<Anime>> task = new Task<>() {
            @Override
            protected List<Anime> call() throws Exception {
                return new AnimeService().getTopAnime();
            }  
        };

        
        task.setOnSucceeded(e ->
                displayAnime(task.getValue())
        );

        new Thread(task).start();

    }

    private void displayAnime(List<Anime> animeList){

        for (Anime anime : animeList) {
            
            // Load the FXML for each anime card
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/AnimeCard.fxml"));

            // Create the card and set the data
            try {

                VBox card = loader.load();
                AnimeCardController controller = loader.getController();

                controller.setAnimeData(anime.getTitle(), anime.getImageUrl(), anime.getScore());

                topAnimeContainer.getChildren().add(card);

            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }
    
}
