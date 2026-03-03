package com.otakuhub.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.otakuhub.model.Anime;
import com.otakuhub.service.AnimeService;
import static com.otakuhub.util.SkeletonLoader.createSkeletonCard;

import java.io.IOException;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.event.ActionEvent;


public class HomeContentController {

    @FXML private VBox genreResultSection;
    @FXML private HBox genreAnimeContainer;  
    @FXML private HBox newToAnimeContainer;
    @FXML private HBox trendingAnimeContainer;
    @FXML private HBox topAnimeContainer;

    AnimeService animeService = new AnimeService();
    private Button currentGenreButton = null;

    private final Map<String, List<Anime>> genreCache = new HashMap<>(); 

    private HomeController homeController;

    public void setHomeController(HomeController homeController) {
        this.homeController = homeController;
    }

    public void initialize() {

        loadAnime(new Task<>() {
            @Override
            protected List<Anime> call() throws Exception {
                return animeService.getTopAnime();
            }
        }, topAnimeContainer);


        loadAnime(new Task<>() {
            @Override
            protected List<Anime> call() throws Exception {
                return animeService.getTrendingAnime();
            }
        }, trendingAnimeContainer);

        loadAnime(new Task<>() {
            @Override
            protected List<Anime> call() throws Exception {
                return animeService.getRecommendedAnime();
            }
        }, newToAnimeContainer);

    }


    // Event handler for genre buttons
    @FXML
    private void handleGenreClick(ActionEvent event) {
        
            Button clickedButton = (Button) event.getSource();
            String genreId = clickedButton.getUserData().toString();


            // If the same genre is clicked again, hide the section
            if (clickedButton == currentGenreButton) {

                clickedButton.getStyleClass().remove("active");

                genreResultSection.setVisible(false);
                genreResultSection.setManaged(false);
                genreAnimeContainer.getChildren().clear();

                currentGenreButton = null;
                return;
            }


            if (currentGenreButton != null) {
                currentGenreButton.getStyleClass().remove("active");
            }

            clickedButton.getStyleClass().add("active");
            currentGenreButton = clickedButton;

            genreAnimeContainer.getChildren().clear();
            
            genreResultSection.setVisible(true);
            genreResultSection.setManaged(true);

            

            // Check if the genre is already cached
            if (genreCache.containsKey(genreId)) {
                displayAnime(genreCache.get(genreId), genreAnimeContainer);
            }
            // if not, load from service and cache it
            else {
                loadAnime(new Task<>() {
                    @Override
                    protected List<Anime> call() throws Exception {
                        List<Anime> list = animeService.getAnimeByGenre(genreId);
                        genreCache.put(genreId, list);
                        return list;
                    }
                }, genreAnimeContainer); 
            }

    }


    // Method to load and display anime
    private void loadAnime(Task<List<Anime>> task, HBox container) {

        // Show skeleton loaders before loading
        container.getChildren().clear();

        for (int i = 0; i < 6; i++) {
            container.getChildren().add(createSkeletonCard());
        }
   
        task.setOnSucceeded(e -> { 
            // Clear skeletons and display anime cards 
            container.getChildren().clear(); 
            displayAnime(task.getValue(), container); 
        });

        task.setOnFailed(e -> task.getException().printStackTrace());

        new Thread(task).start();

    }


    // Method to display anime in the UI
    private void displayAnime(List<Anime> animeList, HBox container) {

        for (Anime anime : animeList) {
            
            // Load the FXML for each anime card
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/AnimeCard.fxml"));

            // Create the card and set the data
            try {

                VBox card = loader.load();
                AnimeCardController controller = loader.getController();

                controller.setHomeController(homeController);
                controller.setAnimeData(anime, homeController);

                container.getChildren().add(card);

            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }
    
}
