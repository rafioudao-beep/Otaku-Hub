package com.otakuhub.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import com.otakuhub.model.Anime;
import com.otakuhub.service.AnimeService;
import com.otakuhub.service.JikanApiException;
import com.otakuhub.util.LoadStatusView;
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

    private static final System.Logger LOGGER = System.getLogger(HomeContentController.class.getName());

    @FXML private VBox genreResultSection;
    @FXML private HBox genreAnimeContainer;
    @FXML private HBox newToAnimeContainer;
    @FXML private HBox trendingAnimeContainer;
    @FXML private HBox topAnimeContainer;

    AnimeService animeService = new AnimeService();
    private Button currentGenreButton = null;

    // Only read and written on the JavaFX thread
    private final Map<String, List<Anime>> genreCache = new HashMap<>();

    // Latest load started for each row: results of older loads are ignored
    private final Map<HBox, Task<List<Anime>>> activeLoads = new HashMap<>();

    private HomeController homeController;

    public void setHomeController(HomeController homeController) {
        this.homeController = homeController;
    }

    public void initialize() {

        loadAnime(animeService::getTopAnime, topAnimeContainer, null);
        loadAnime(animeService::getTrendingAnime, trendingAnimeContainer, null);
        loadAnime(animeService::getRecommendedAnime, newToAnimeContainer, null);

    }


    // Event handler for genre buttons
    @FXML
    private void handleGenreClick(ActionEvent event) {

            Button clickedButton = (Button) event.getSource();
            String genreId = clickedButton.getUserData().toString();

            // A pending load for the previous genre must not overwrite this one
            cancelLoad(genreAnimeContainer);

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
                loadAnime(() -> animeService.getAnimeByGenre(genreId),
                        genreAnimeContainer,
                        list -> genreCache.put(genreId, list));
            }

    }


    // Load anime in the background and show them in the container.
    // While loading: skeleton cards. On failure: an error message with a Retry button.
    // onLoaded (optional) runs on the JavaFX thread with the loaded list.
    private void loadAnime(Callable<List<Anime>> loader, HBox container, Consumer<List<Anime>> onLoaded) {

        cancelLoad(container);

        // Show skeleton loaders before loading
        container.getChildren().clear();

        for (int i = 0; i < 6; i++) {
            container.getChildren().add(createSkeletonCard());
        }

        Task<List<Anime>> task = new Task<>() {
            @Override
            protected List<Anime> call() throws Exception {
                return loader.call();
            }
        };

        activeLoads.put(container, task);

        task.setOnSucceeded(e -> {
            if (!finishLoad(container, task)) return;

            List<Anime> animeList = task.getValue();

            if (onLoaded != null) {
                onLoaded.accept(animeList);
            }

            // Clear skeletons and display anime cards
            container.getChildren().clear();
            displayAnime(animeList, container);
        });

        task.setOnFailed(e -> {
            if (!finishLoad(container, task)) return;

            Throwable error = task.getException();
            LOGGER.log(System.Logger.Level.WARNING, "Failed to load anime list", error);

            container.getChildren().setAll(LoadStatusView.createError(
                    JikanApiException.userMessageFor(error),
                    () -> loadAnime(loader, container, onLoaded)));
        });

        Thread thread = new Thread(task, "anime-loader");
        // Do not keep the application alive once the window is closed
        thread.setDaemon(true);
        thread.start();

    }

    // Stop the load running for this container, if any
    private void cancelLoad(HBox container) {

        Task<List<Anime>> task = activeLoads.remove(container);

        if (task != null) {
            task.cancel();
        }
    }

    // True if the task is still the latest load for this container
    private boolean finishLoad(HBox container, Task<List<Anime>> task) {

        if (activeLoads.get(container) != task) {
            return false;
        }

        activeLoads.remove(container);
        return true;
    }


    // Method to display anime in the UI
    private void displayAnime(List<Anime> animeList, HBox container) {

        if (animeList.isEmpty()) {
            container.getChildren().add(LoadStatusView.createEmpty("No anime found."));
            return;
        }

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
                LOGGER.log(System.Logger.Level.ERROR, "Failed to create anime card", e);
            }

        }

    }

}
