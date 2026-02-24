package com.otakuhub.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.event.ActionEvent;
import javafx.concurrent.Task;

import com.otakuhub.model.Anime;
import com.otakuhub.service.AnimeService;
import static com.otakuhub.util.ApiDataCleaner.cleanSynopsis;

public class AnimeDetailsController {

    @FXML private Button backButton;
    @FXML private ImageView animeView;
    @FXML private Label animeTitleLabel;
    @FXML private Label scoreLabel;
    @FXML private Label typeLabel;
    @FXML private Label statusLabel;
    @FXML private Label studiosLabel;
    @FXML private Label episodesLabel;
    @FXML private Label yearLabel;
    @FXML private Label genresLabel;
    @FXML private TextArea synopsisArea;

    private AnimeService animeService = new AnimeService();
    private HomeController homeController;
    private Anime anime; 

    public void setHomeController(HomeController homeController) {
        this.homeController = homeController;
    }


    public void setAnime(Anime anime) {

        this.anime = anime;
         
        Task<Anime> task = new Task<>() {
            @Override
            protected Anime call() throws Exception {
                return animeService.getAnimeDetails(anime.getId());
            }
        };

        task.setOnSucceeded(e -> setAnimeDetails(task.getValue()));
        task.setOnFailed(e -> task.getException().printStackTrace());

        new Thread(task).start();

    }

    
    public void setAnimeDetails(Anime anime) {
        
        animeView.setImage(new Image(anime.getImageUrl(), true));
        animeTitleLabel.setText(anime.getTitle());
        scoreLabel.setText(String.valueOf(anime.getScore()));
        typeLabel.setText(anime.getType());
        statusLabel.setText(anime.getStatus());
        studiosLabel.setText(String.join(", ", anime.getStudios()));
        episodesLabel.setText(String.valueOf(anime.getEpisodes()));
        yearLabel.setText(anime.getYear());
        genresLabel.setText(String.join(", ", anime.getGenres()));
        synopsisArea.setText(cleanSynopsis(anime.getSynopsis()));
    }


    @FXML
    public void backToHome(ActionEvent event) {
        homeController.showHomeContent();
    }

    
}
