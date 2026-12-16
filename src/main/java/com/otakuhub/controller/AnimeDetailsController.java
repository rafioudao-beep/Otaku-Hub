package com.otakuhub.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.event.ActionEvent;
import javafx.concurrent.Task;

import com.otakuhub.model.Anime;
import com.otakuhub.model.AnimeDetails;
import com.otakuhub.navigation.Navigator;
import com.otakuhub.util.StatusBadge;
import com.otakuhub.service.AnimeService;
import com.otakuhub.service.AnimeApiException;
import static com.otakuhub.util.ApiDataCleaner.cleanSynopsis;

public class AnimeDetailsController {

    private static final System.Logger LOGGER = System.getLogger(AnimeDetailsController.class.getName());

    @FXML private Button backButton;
    @FXML private Button retryButton;
    @FXML private ImageView animeView;
    @FXML private Label animeTitleLabel;
    @FXML private Label scoreLabel;
    @FXML private Label typeLabel;
    @FXML private Label statusBadge;
    @FXML private Label studiosLabel;
    @FXML private Label episodesLabel;
    @FXML private Label yearLabel;
    @FXML private FlowPane genresPane;
    @FXML private Label synopsisArea;

    private AnimeService animeService = new AnimeService();
    private Navigator navigator;
    private Anime anime;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }


    public void setAnime(Anime anime) {

        this.anime = anime;

        // Show what the card already knows while the full details load
        animeView.setImage(new Image(anime.getImageUrl(), true));
        animeTitleLabel.setText(anime.getTitle());
        scoreLabel.setText(String.valueOf(anime.getScore()));

        loadDetails();
    }


    private void loadDetails() {

        setRetryVisible(false);
        synopsisArea.setText("Loading details...");

        int animeId = anime.getId();

        Task<AnimeDetails> task = new Task<>() {
            @Override
            protected AnimeDetails call() throws Exception {
                return animeService.getAnimeDetails(animeId);
            }
        };

        task.setOnSucceeded(e -> setAnimeDetails(task.getValue().anime()));

        task.setOnFailed(e -> {
            Throwable error = task.getException();
            LOGGER.log(System.Logger.Level.WARNING, "Failed to load details of anime " + animeId, error);

            synopsisArea.setText(AnimeApiException.userMessageFor(error));
            setRetryVisible(true);
        });

        Thread thread = new Thread(task, "anime-details-loader");
        // Do not keep the application alive once the window is closed
        thread.setDaemon(true);
        thread.start();
    }


    public void setAnimeDetails(Anime anime) {

        animeView.setImage(new Image(anime.getImageUrl(), true));
        animeTitleLabel.setText(anime.getTitle());
        scoreLabel.setText(String.valueOf(anime.getScore()));
        typeLabel.setText(anime.getType());
        statusBadge.setText(anime.getStatus());
        statusBadge.getStyleClass().setAll(StatusBadge.BASE_STYLE_CLASS, StatusBadge.styleClassFor(anime.getStatus()));
        studiosLabel.setText(String.join(", ", anime.getStudios()));
        // 0 means unknown, e.g. a series still airing
        episodesLabel.setText(anime.getEpisodes() > 0 ? String.valueOf(anime.getEpisodes()) : "Unknown");
        yearLabel.setText(anime.getYear());
        genresPane.getChildren().clear();
        for (String genre : anime.getGenres()) {
            Label chip = new Label(genre);
            chip.getStyleClass().add("chip");
            genresPane.getChildren().add(chip);
        }
        synopsisArea.setText(cleanSynopsis(anime.getSynopsis()));
    }


    private void setRetryVisible(boolean visible) {
        retryButton.setVisible(visible);
        retryButton.setManaged(visible);
    }


    @FXML
    private void retryLoad(ActionEvent event) {
        loadDetails();
    }


    @FXML
    private void goBack(ActionEvent event) {
        navigator.back();
    }


}
