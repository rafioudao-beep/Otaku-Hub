package com.otakuhub.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import com.otakuhub.model.Anime;
import com.otakuhub.model.FeaturedAnime;
import com.otakuhub.service.BrowseQuery;
import com.otakuhub.model.HomeSections;
import com.otakuhub.navigation.Navigator;
import com.otakuhub.service.AnimeService;
import com.otakuhub.service.AnimeApiException;
import com.otakuhub.util.LoadStatusView;
import static com.otakuhub.util.SkeletonLoader.createSkeletonCard;

import java.io.IOException;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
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
    private final Map<HBox, Task<?>> activeLoads = new HashMap<>();

    private Navigator navigator;
    private Consumer<BrowsePreset> openResults;

    @FXML private StackPane bannerHolder;
    @FXML private Button genreSeeMore;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    /** How "See more" opens a results page (set by HomeController, which owns the sections). */
    public void setOpenResults(Consumer<BrowsePreset> openResults) {
        this.openResults = openResults;
    }

    public void initialize() {

        // The three home rows come from a single API request
        load(animeService::getHomeSections,
                List.of(trendingAnimeContainer, topAnimeContainer, newToAnimeContainer),
                sections -> {
                    showBanner(sections.getFeatured());
                    displayAnime(sections.getTrending(), trendingAnimeContainer);
                    displayAnime(sections.getClassics(), topAnimeContainer);
                    displayAnime(sections.getNewToAnime(), newToAnimeContainer);
                });

    }


    private void showBanner(List<FeaturedAnime> featured) {
        if (featured.isEmpty()) {
            return;
        }
        bannerHolder.getChildren().setAll(new FeaturedBanner(featured, anime -> DetailsPage.open(anime, navigator)));
        bannerHolder.setVisible(true);
        bannerHolder.setManaged(true);
    }

    // "See more" on a home row: the results page with the row's sort and filters
    @FXML
    private void seeMore(ActionEvent event) {

        String row = ((Button) event.getSource()).getUserData().toString();

        BrowsePreset preset = switch (row) {
            case "trending" -> BrowsePreset.custom("Trending anime",
                    BrowseQuery.empty().withSort("TRENDING_DESC"));
            case "classics" -> BrowsePreset.custom("Classic anime",
                    BrowseQuery.empty().withStatus("FINISHED").withSort("POPULARITY_DESC"));
            case "newToAnime" -> BrowsePreset.custom("New to anime",
                    BrowseQuery.empty().withFormat("TV").withSort("SCORE_DESC"));
            default -> throw new IllegalStateException("Unknown home row " + row);
        };

        openResults.accept(preset);
    }

    @FXML
    private void seeMoreGenre(ActionEvent event) {
        if (currentGenreButton != null) {
            String genre = currentGenreButton.getUserData().toString();
            openResults.accept(BrowsePreset.custom(genre, BrowseQuery.empty().withGenre(genre)));
        }
    }

    // Event handler for genre buttons
    @FXML
    private void handleGenreClick(ActionEvent event) {

            Button clickedButton = (Button) event.getSource();
            // AniList genre name, e.g. "Slice of Life"
            String genre = clickedButton.getUserData().toString();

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
            genreSeeMore.setText("See all " + genre);

            genreAnimeContainer.getChildren().clear();

            genreResultSection.setVisible(true);
            genreResultSection.setManaged(true);



            // Check if the genre is already cached
            if (genreCache.containsKey(genre)) {
                displayAnime(genreCache.get(genre), genreAnimeContainer);
            }
            // if not, load from service and cache it
            else {
                load(() -> animeService.getAnimeByGenre(genre),
                        List.of(genreAnimeContainer),
                        list -> {
                            genreCache.put(genre, list);
                            displayAnime(list, genreAnimeContainer);
                        });
            }

    }


    // Load data in the background, then hand it to onLoaded on the JavaFX thread.
    // While loading, the containers show skeleton cards; on failure, each one shows
    // an error message with a Retry button that restarts the whole load.
    private <T> void load(Callable<T> loader, List<HBox> containers, Consumer<T> onLoaded) {

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return loader.call();
            }
        };

        for (HBox container : containers) {
            cancelLoad(container);

            // Show skeleton loaders before loading
            container.getChildren().clear();

            for (int i = 0; i < 6; i++) {
                container.getChildren().add(createSkeletonCard());
            }

            activeLoads.put(container, task);
        }

        task.setOnSucceeded(e -> {
            if (!finishLoad(containers, task)) return;

            // Clear skeletons before the anime cards are added
            containers.forEach(container -> container.getChildren().clear());
            onLoaded.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            if (!finishLoad(containers, task)) return;

            Throwable error = task.getException();
            LOGGER.log(System.Logger.Level.WARNING, "Failed to load anime", error);

            String message = AnimeApiException.userMessageFor(error);

            for (HBox container : containers) {
                container.getChildren().setAll(LoadStatusView.createError(
                        message, () -> load(loader, containers, onLoaded)));
            }
        });

        Thread thread = new Thread(task, "anime-loader");
        // Do not keep the application alive once the window is closed
        thread.setDaemon(true);
        thread.start();

    }

    // Stop the load running for this container, if any
    private void cancelLoad(HBox container) {

        Task<?> task = activeLoads.remove(container);

        if (task != null && !activeLoads.containsValue(task)) {
            task.cancel();
        }
    }

    // True if the task is still the latest load for all its containers
    private boolean finishLoad(List<HBox> containers, Task<?> task) {

        for (HBox container : containers) {
            if (activeLoads.get(container) != task) {
                return false;
            }
        }

        containers.forEach(activeLoads::remove);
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

                controller.setAnimeData(anime, navigator);

                container.getChildren().add(card);

            } catch (IOException e) {
                LOGGER.log(System.Logger.Level.ERROR, "Failed to create anime card", e);
            }

        }

    }

}
