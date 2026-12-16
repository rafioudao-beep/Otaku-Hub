package com.otakuhub.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiFunction;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import com.otakuhub.model.Anime;
import com.otakuhub.model.AnimePage;
import com.otakuhub.model.AnimeSeason;
import com.otakuhub.model.SeasonRef;
import com.otakuhub.navigation.Navigator;
import com.otakuhub.service.AnimeApiException;
import com.otakuhub.service.AnimeService;
import com.otakuhub.service.BrowseQuery;
import com.otakuhub.util.LoadStatusView;
import com.otakuhub.util.PagedLoader;
import com.otakuhub.util.SkeletonLoader;

/** Results grid with filters, used for search results, Movies and Season. */
public class BrowseController {

    private static final System.Logger LOGGER = System.getLogger(BrowseController.class.getName());

    // Load the next page when the user is this close to the bottom
    private static final double LOAD_MORE_DISTANCE = 600;
    private static final int SKELETON_COUNT = 12;
    private static final int OLDEST_YEAR = 1960;

    private static final List<String> GENRES = List.of(
            "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy", "Horror", "Mahou Shoujo",
            "Mecha", "Music", "Mystery", "Psychological", "Romance", "Sci-Fi", "Slice of Life",
            "Sports", "Supernatural", "Thriller");

    @FXML private ScrollPane scrollPane;
    @FXML private Label titleLabel;
    @FXML private HBox seasonNav;
    @FXML private FlowPane filterBar;
    @FXML private FlowPane grid;
    @FXML private VBox footer;

    private final AnimeService animeService = new AnimeService();
    private final PagedLoader loader = new PagedLoader();

    private Navigator navigator;
    private BrowsePreset preset;
    private SeasonRef season;
    private BrowseQuery query;

    // The page request in flight, cancelled when the filters change so it does not use up the rate limit
    private Task<AnimePage> currentTask;

    /** A filter value with the text shown for it; a null value means "any". */
    public record Choice<T>(String label, T value) {
        @Override
        public String toString() {
            return label;
        }
    }

    @FXML
    private void initialize() {
        scrollPane.vvalueProperty().addListener((obs, oldValue, newValue) -> loadMoreIfNearBottom());
        scrollPane.heightProperty().addListener((obs, oldValue, newValue) -> loadMoreIfNearBottom());
    }

    public void configure(BrowsePreset preset, Navigator navigator) {
        this.preset = preset;
        this.navigator = navigator;
        this.season = preset.season();
        this.query = preset.baseQuery();

        if (preset.isSeasonal()) {
            seasonNav.setVisible(true);
            seasonNav.setManaged(true);
        }

        buildFilters();
        reload();
    }


    // Filters

    private void buildFilters() {

        List<Choice<String>> genres = new ArrayList<>();
        genres.add(new Choice<>("Any genre", null));
        GENRES.forEach(genre -> genres.add(new Choice<>(genre, genre)));
        addFilter(genres, query.genre(), BrowseQuery::withGenre);

        if (!preset.isSeasonal()) {
            List<Choice<Integer>> years = new ArrayList<>();
            years.add(new Choice<>("Any year", null));
            for (int year = LocalDate.now().getYear() + 1; year >= OLDEST_YEAR; year--) {
                years.add(new Choice<>(String.valueOf(year), year));
            }
            addFilter(years, query.year(), BrowseQuery::withYear);

            List<Choice<AnimeSeason>> seasons = new ArrayList<>();
            seasons.add(new Choice<>("Any season", null));
            for (AnimeSeason value : AnimeSeason.values()) {
                seasons.add(new Choice<>(value.label(), value));
            }
            addFilter(seasons, query.season(), BrowseQuery::withSeason);
        }

        if (!preset.hideFormat()) {
            addFilter(List.of(
                    new Choice<>("Any format", null),
                    new Choice<>("TV", "TV"),
                    new Choice<>("TV Short", "TV_SHORT"),
                    new Choice<>("Movie", "MOVIE"),
                    new Choice<>("Special", "SPECIAL"),
                    new Choice<>("OVA", "OVA"),
                    new Choice<>("ONA", "ONA"),
                    new Choice<>("Music", "MUSIC")), query.format(), BrowseQuery::withFormat);
        }

        addFilter(List.of(
                new Choice<>("Any status", null),
                new Choice<>("Airing", "RELEASING"),
                new Choice<>("Finished", "FINISHED"),
                new Choice<>("Not yet aired", "NOT_YET_RELEASED"),
                new Choice<>("Cancelled", "CANCELLED"),
                new Choice<>("On hiatus", "HIATUS")), query.status(), BrowseQuery::withStatus);

        List<Choice<String>> sorts = new ArrayList<>();
        if (preset.offerRelevance()) {
            sorts.add(new Choice<>("Sort: Relevance", BrowsePreset.RELEVANCE_SORT));
        }
        sorts.add(new Choice<>("Sort: Popularity", "POPULARITY_DESC"));
        sorts.add(new Choice<>("Sort: Score", "SCORE_DESC"));
        sorts.add(new Choice<>("Sort: Trending", "TRENDING_DESC"));
        sorts.add(new Choice<>("Sort: Newest", "START_DATE_DESC"));
        sorts.add(new Choice<>("Sort: Title", "TITLE_ROMAJI"));
        addFilter(sorts, query.sort() == null ? BrowseQuery.DEFAULT_SORT : query.sort(), BrowseQuery::withSort);
    }

    private <T> void addFilter(List<Choice<T>> choices, T selected,
            BiFunction<BrowseQuery, T, BrowseQuery> apply) {

        ComboBox<Choice<T>> box = new ComboBox<>();
        box.getItems().setAll(choices);
        box.getStyleClass().add("filter-box");
        box.setVisibleRowCount(12);

        box.getSelectionModel().select(choices.stream()
                .filter(choice -> java.util.Objects.equals(choice.value(), selected))
                .findFirst()
                .orElse(choices.get(0)));

        box.valueProperty().addListener((obs, oldChoice, newChoice) -> {
            if (newChoice != null) {
                query = apply.apply(query, newChoice.value());
                reload();
            }
        });

        filterBar.getChildren().add(box);
    }


    // Season header

    @FXML
    private void previousSeason() {
        changeSeason(season.previous());
    }

    @FXML
    private void nextSeason() {
        changeSeason(season.next());
    }

    private void changeSeason(SeasonRef newSeason) {
        season = newSeason;
        reload();
    }


    // Loading

    /** Start over from page 1 with the current filters. */
    private void reload() {

        titleLabel.setText(preset.isSeasonal() ? season.label() : preset.title());

        if (currentTask != null) {
            currentTask.cancel(true);
        }

        loader.reset();
        grid.getChildren().clear();
        footer.getChildren().clear();
        scrollPane.setVvalue(0);

        for (int i = 0; i < SKELETON_COUNT; i++) {
            grid.getChildren().add(SkeletonLoader.createSkeletonCard());
        }

        loadNextPage();
    }

    private void loadMoreIfNearBottom() {

        if (loader.loadedPages() == 0 || !loader.hasMore() || loader.isLoading()) {
            return;
        }

        // Measure after the new cards are laid out, or the page looks empty and loads again
        scrollPane.layout();

        double hidden = scrollPane.getContent().getBoundsInLocal().getHeight()
                - scrollPane.getViewportBounds().getHeight();
        double belowViewport = hidden * (1 - scrollPane.getVvalue());

        if (hidden <= 0 || belowViewport < LOAD_MORE_DISTANCE) {
            loadNextPage();
        }
    }

    private void loadNextPage() {

        OptionalInt next = loader.nextPageToLoad();
        if (next.isEmpty()) {
            return;
        }

        int page = next.getAsInt();
        long generation = loader.generation();
        BrowseQuery pageQuery = effectiveQuery();

        if (page > 1) {
            showFooterMessage("Loading more…");
        }

        Task<AnimePage> task = new Task<>() {
            @Override
            protected AnimePage call() throws IOException {
                return animeService.browse(pageQuery, page);
            }
        };

        task.setOnSucceeded(e -> {
            AnimePage result = task.getValue();
            if (loader.complete(generation, result)) {
                showPage(result);
            }
        });

        task.setOnFailed(e -> {
            if (generation != loader.generation()) {
                return;
            }
            loader.fail(generation);
            showFailure(page, AnimeApiException.userMessageFor(task.getException()));
        });

        currentTask = task;

        Thread thread = new Thread(task, "browse-page-" + page);
        thread.setDaemon(true);
        thread.start();
    }

    private BrowseQuery effectiveQuery() {
        return preset.isSeasonal()
                ? query.withSeason(season.season()).withYear(season.year())
                : query;
    }

    private void showPage(AnimePage result) {

        if (result.page() == 1) {
            grid.getChildren().clear();
        }
        footer.getChildren().clear();

        if (result.page() == 1 && result.items().isEmpty()) {
            footer.getChildren().add(LoadStatusView.createEmpty("No anime match these filters."));
            return;
        }

        for (Anime anime : result.items()) {
            addCard(anime);
        }

        if (!result.hasNextPage()) {
            showFooterMessage("You've reached the end.");
        }

        // A tall window may show the whole page: fetch the next one without waiting for a scroll
        Platform.runLater(this::loadMoreIfNearBottom);
    }

    private void showFailure(int page, String message) {

        footer.getChildren().clear();

        if (page == 1) {
            grid.getChildren().clear();
            footer.getChildren().add(LoadStatusView.createError(message, this::reload));
        } else {
            Button retry = new Button("Retry");
            retry.getStyleClass().add("retry-btn");
            retry.setOnAction(e -> loadNextPage());

            Label label = new Label(message);
            label.getStyleClass().add("load-empty-message");
            label.setWrapText(true);

            footer.getChildren().addAll(label, retry);
        }
    }

    private void showFooterMessage(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("load-empty-message");
        footer.getChildren().setAll(label);
    }

    private void addCard(Anime anime) {

        FXMLLoader cardLoader = new FXMLLoader(getClass().getResource("/com/otakuhub/view/AnimeCard.fxml"));

        try {
            VBox card = cardLoader.load();
            AnimeCardController controller = cardLoader.getController();
            controller.setAnimeData(anime, navigator);
            grid.getChildren().add(card);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.ERROR, "Failed to create anime card", e);
        }
    }
}
