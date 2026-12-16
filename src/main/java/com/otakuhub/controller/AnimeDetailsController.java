package com.otakuhub.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;
import javafx.event.ActionEvent;
import javafx.concurrent.Task;

import org.kordamp.ikonli.javafx.FontIcon;

import com.otakuhub.model.Anime;
import com.otakuhub.model.AnimeDetails;
import com.otakuhub.model.ListEntry;
import com.otakuhub.model.ListStatus;
import com.otakuhub.model.MyList;
import com.otakuhub.service.MyListStore;
import com.otakuhub.model.AnimeDetails.CharacterRole;
import com.otakuhub.model.AnimeDetails.ExternalLink;
import com.otakuhub.model.AnimeDetails.RelatedAnime;
import com.otakuhub.util.LinkOpener;
import com.otakuhub.util.UntilAiring;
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
    @FXML private StackPane heroPane;
    @FXML private Region bannerView;
    @FXML private Region bannerShade;
    @FXML private Label nextEpisodeLabel;
    @FXML private FlowPane linksPane;
    @FXML private VBox charactersSection;
    @FXML private FlowPane charactersPane;
    @FXML private VBox relatedSection;
    @FXML private HBox relatedRow;
    @FXML private VBox recommendationsSection;
    @FXML private HBox recommendationsRow;
    @FXML private MenuButton listButton;
    @FXML private FontIcon listIcon;
    @FXML private HBox progressBox;
    @FXML private Label progressLabel;
    @FXML private Button minusButton;
    @FXML private Button plusButton;

    private final MyList myList = MyListStore.shared();
    private final Runnable listListener = this::showListState;
    // The full anime once details are loaded: the list needs its episode count
    private Anime loadedAnime;

    private static final double PORTRAIT_WIDTH = 56;
    private static final double PORTRAIT_HEIGHT = 80;
    private static final double CHARACTER_TILE_WIDTH = 260;
    private static final Duration COPIED_MESSAGE_TIME = Duration.ofSeconds(3);

    private AnimeService animeService = new AnimeService();
    private Navigator navigator;
    private Anime anime;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }


    public void setAnime(Anime anime) {

        this.anime = anime;

        // Follow list changes (made here or elsewhere) only while this page is on screen
        animeView.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                myList.removeListener(listListener);
            } else {
                myList.removeListener(listListener);
                myList.addListener(listListener);
                showListState();
            }
        });
        buildListMenu();
        showListState();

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

        task.setOnSucceeded(e -> {
            AnimeDetails details = task.getValue();
            loadedAnime = details.anime();
            listButton.setDisable(false);
            showListState();
            setAnimeDetails(details.anime());
            showExtras(details);
        });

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


    private void buildListMenu() {
        listButton.getItems().clear();
        for (ListStatus status : ListStatus.values()) {
            MenuItem item = new MenuItem(status.label());
            item.setOnAction(e -> myList.put(loadedAnime, status));
            listButton.getItems().add(item);
        }
        MenuItem remove = new MenuItem("Remove from my list");
        remove.getStyleClass().add("list-remove");
        remove.setOnAction(e -> myList.remove(anime.getId()));
        listButton.getItems().addAll(new SeparatorMenuItem(), remove);
    }

    // Button text, menu and episode counter from the list
    private void showListState() {

        Optional<ListEntry> entry = myList.get(anime.getId());
        boolean listed = entry.isPresent();

        listButton.setText(listed ? entry.get().status().label() : "Add to my list");
        listIcon.setIconLiteral(listed ? "fas-check" : "fas-plus");
        listButton.getStyleClass().remove("listed");
        if (listed) {
            listButton.getStyleClass().add("listed");
        }
        // The separator and "Remove" only make sense for a listed anime
        int count = listButton.getItems().size();
        listButton.getItems().get(count - 1).setVisible(listed);
        listButton.getItems().get(count - 2).setVisible(listed);

        boolean showProgress = listed && entry.get().status() != ListStatus.PLAN_TO_WATCH;
        progressBox.setVisible(showProgress);
        progressBox.setManaged(showProgress);
        if (showProgress) {
            ListEntry current = entry.get();
            progressLabel.setText("Episode " + current.progress()
                    + (current.totalEpisodes() > 0 ? " / " + current.totalEpisodes() : ""));
            minusButton.setDisable(current.progress() == 0);
            plusButton.setDisable(current.totalEpisodes() > 0 && current.progress() >= current.totalEpisodes());
        }
    }

    @FXML
    private void episodeWatched(ActionEvent event) {
        myList.increment(anime.getId());
    }

    @FXML
    private void episodeBack(ActionEvent event) {
        myList.decrement(anime.getId());
    }

    // Banner, next episode, links, characters, related anime and recommendations
    private void showExtras(AnimeDetails details) {

        if (details.bannerUrl() != null) {
            // "cover": fill the banner area and crop, so it follows the window width both ways
            bannerView.setBackground(new Background(new BackgroundImage(new Image(details.bannerUrl(), true),
                    BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
                    new BackgroundSize(100, 100, true, true, false, true))));
            show(bannerView, true);
            show(bannerShade, true);
            heroPane.getStyleClass().add("has-banner");
        }

        if (details.nextEpisode() != null) {
            Duration remaining = Duration.between(Instant.now(),
                    Instant.ofEpochSecond(details.nextEpisode().airingAt()));
            nextEpisodeLabel.setText("Episode " + details.nextEpisode().episode()
                    + " airs in " + UntilAiring.format(remaining));
            show(nextEpisodeLabel, true);
        }

        linksPane.getChildren().clear();
        if (details.trailerUrl() != null) {
            linksPane.getChildren().add(linkButton("Trailer", "fab-youtube", details.trailerUrl()));
        }
        for (ExternalLink link : details.streamingLinks()) {
            linksPane.getChildren().add(linkButton(link.site(), "fas-play-circle", link.url()));
        }
        show(linksPane, !linksPane.getChildren().isEmpty());

        charactersPane.getChildren().clear();
        for (CharacterRole character : details.characters()) {
            charactersPane.getChildren().add(characterTile(character));
        }
        show(charactersSection, !details.characters().isEmpty());

        relatedRow.getChildren().clear();
        for (RelatedAnime related : details.related()) {
            Label relation = new Label(related.relation());
            relation.getStyleClass().add("relation-chip");
            VBox box = new VBox(8, relation, AnimeCards.create(related.anime(), navigator));
            relatedRow.getChildren().add(box);
        }
        show(relatedSection, !details.related().isEmpty());

        recommendationsRow.getChildren().clear();
        for (Anime recommendation : details.recommendations()) {
            recommendationsRow.getChildren().add(AnimeCards.create(recommendation, navigator));
        }
        show(recommendationsSection, !details.recommendations().isEmpty());
    }

    private Button linkButton(String text, String icon, String url) {
        FontIcon graphic = new FontIcon(icon);
        graphic.getStyleClass().add("link-icon");

        Button button = new Button(text, graphic);
        button.getStyleClass().add("link-chip");
        button.setOnAction(e -> LinkOpener.open(url, this::showLinkCopied));
        return button;
    }

    // No browser could be opened: the link is in the clipboard, say so for a moment
    private void showLinkCopied() {
        Label message = new Label("Link copied to the clipboard");
        message.getStyleClass().add("link-copied");
        linksPane.getChildren().add(message);

        PauseTransition pause = new PauseTransition(javafx.util.Duration.millis(COPIED_MESSAGE_TIME.toMillis()));
        pause.setOnFinished(e -> linksPane.getChildren().remove(message));
        pause.play();
    }

    private static HBox characterTile(CharacterRole character) {

        ImageView portrait = new ImageView();
        if (character.imageUrl() != null) {
            portrait.setImage(new Image(character.imageUrl(), PORTRAIT_WIDTH, PORTRAIT_HEIGHT, false, true, true));
        }
        portrait.setFitWidth(PORTRAIT_WIDTH);
        portrait.setFitHeight(PORTRAIT_HEIGHT);
        Rectangle clip = new Rectangle(PORTRAIT_WIDTH, PORTRAIT_HEIGHT);
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        portrait.setClip(clip);

        StackPane frame = new StackPane(portrait);
        frame.getStyleClass().add("character-portrait");
        frame.setMinSize(PORTRAIT_WIDTH, PORTRAIT_HEIGHT);
        frame.setMaxSize(PORTRAIT_WIDTH, PORTRAIT_HEIGHT);

        Label name = new Label(character.name());
        name.getStyleClass().add("character-name");
        Label role = new Label(character.role());
        role.getStyleClass().add("character-role");

        VBox text = new VBox(2, name, role);
        if (character.voiceActor() != null) {
            Label actor = new Label(character.voiceActor());
            actor.getStyleClass().add("character-actor");
            text.getChildren().add(actor);
        }
        text.setAlignment(Pos.CENTER_LEFT);

        HBox tile = new HBox(12, frame, text);
        tile.setAlignment(Pos.CENTER_LEFT);
        tile.setPrefWidth(CHARACTER_TILE_WIDTH);
        tile.getStyleClass().add("character-tile");
        return tile;
    }

    private static void show(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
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
