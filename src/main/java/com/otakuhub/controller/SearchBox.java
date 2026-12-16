package com.otakuhub.controller;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import com.otakuhub.model.Anime;
import com.otakuhub.navigation.Navigator;
import com.otakuhub.service.AnimeService;
import com.otakuhub.util.SuggestionCache;

/**
 * Suggestions under the top-bar search field. AniList allows few requests per minute,
 * so a request is sent only after a pause in typing, and answers are cached.
 */
final class SearchBox {

    private static final Duration TYPING_PAUSE = Duration.millis(350);
    private static final int MIN_CHARACTERS = 2;
    private static final double POPUP_WIDTH = 380;
    private static final double COVER_WIDTH = 40;
    private static final double COVER_HEIGHT = 56;

    private final TextField field;
    private final Navigator navigator;
    private final Consumer<String> openResults;

    private final AnimeService animeService = new AnimeService();
    private final SuggestionCache cache = new SuggestionCache();
    private final ContextMenu popup = new ContextMenu();
    private final PauseTransition typingPause = new PauseTransition(TYPING_PAUSE);

    // Bumped on every keystroke: an answer for older text is dropped
    private long requestToken;

    // Cancelled when the text changes: a request still waiting for its turn is never sent
    private Task<List<Anime>> currentTask;

    SearchBox(TextField field, Navigator navigator, Consumer<String> openResults) {
        this.field = field;
        this.navigator = navigator;
        this.openResults = openResults;

        popup.getStyleClass().add("suggestions");
        popup.setAutoFix(true);

        typingPause.setOnFinished(e -> suggest(field.getText()));

        field.textProperty().addListener((obs, oldText, newText) -> {
            requestToken++;
            cancelCurrentTask();
            if (newText == null || newText.trim().length() < MIN_CHARACTERS) {
                typingPause.stop();
                popup.hide();
            } else {
                typingPause.playFromStart();
            }
        });

        // Enter opens the full results page
        field.setOnAction(e -> submit());

        field.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                popup.hide();
            } else if (e.getCode() == KeyCode.DOWN && popup.isShowing()) {
                focusFirstSuggestion();
                e.consume();
            }
        });
    }

    private void submit() {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        typingPause.stop();
        requestToken++;
        cancelCurrentTask();
        popup.hide();
        openResults.accept(text);
    }

    private void suggest(String text) {

        long token = requestToken;

        var cached = cache.get(text);
        if (cached.isPresent()) {
            show(text, cached.get());
            return;
        }

        Task<List<Anime>> task = new Task<>() {
            @Override
            protected List<Anime> call() throws IOException {
                return animeService.suggest(text);
            }
        };

        task.setOnSucceeded(e -> {
            cache.put(text, task.getValue());
            if (token == requestToken) {
                show(text, task.getValue());
            }
        });

        task.setOnFailed(e -> {
            if (token == requestToken) {
                showMessage("Suggestions are unavailable. Press Enter to search.");
            }
        });

        currentTask = task;

        Thread thread = new Thread(task, "search-suggestions");
        thread.setDaemon(true);
        thread.start();
    }

    private void cancelCurrentTask() {
        if (currentTask != null) {
            currentTask.cancel(true);
            currentTask = null;
        }
    }

    private void show(String text, List<Anime> suggestions) {

        popup.getItems().clear();

        if (suggestions.isEmpty()) {
            // AniList matches whole words: "frier" finds nothing, "frieren" does
            popup.getItems().add(messageItem("No match yet. Keep typing a whole word."));
        }

        for (Anime anime : suggestions) {
            CustomMenuItem item = new CustomMenuItem(suggestionRow(anime), true);
            item.setOnAction(e -> {
                popup.hide();
                DetailsPage.open(anime, navigator);
            });
            popup.getItems().add(item);
        }

        popup.getItems().add(new SeparatorMenuItem());

        Label seeAll = new Label("See all results for “" + text.trim() + "”");
        seeAll.getStyleClass().add("suggestion-see-all");
        CustomMenuItem seeAllItem = new CustomMenuItem(seeAll, true);
        seeAllItem.setOnAction(e -> submit());
        popup.getItems().add(seeAllItem);

        showPopup();
    }

    private void showMessage(String text) {
        popup.getItems().setAll(messageItem(text));
        showPopup();
    }

    private void showPopup() {
        // Only while the user is still in the field (not after Enter or a click elsewhere)
        if (!popup.isShowing() && field.getScene() != null && field.getScene().getFocusOwner() == field) {
            popup.show(field, Side.BOTTOM, 0, 4);
        }
    }

    private void focusFirstSuggestion() {
        Node first = popup.getSkin() == null ? null : popup.getSkin().getNode().lookup(".menu-item");
        if (first != null) {
            first.requestFocus();
        }
    }

    private static CustomMenuItem messageItem(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("suggestion-message");
        label.setWrapText(true);
        label.setPrefWidth(POPUP_WIDTH);
        return new CustomMenuItem(label, false);
    }

    private static HBox suggestionRow(Anime anime) {

        ImageView cover = new ImageView(new Image(anime.getImageUrl(), COVER_WIDTH, COVER_HEIGHT, false, true, true));
        cover.setFitWidth(COVER_WIDTH);
        cover.setFitHeight(COVER_HEIGHT);
        Rectangle clip = new Rectangle(COVER_WIDTH, COVER_HEIGHT);
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        cover.setClip(clip);

        Label title = new Label(anime.getTitle());
        title.getStyleClass().add("suggestion-title");
        title.setMaxWidth(POPUP_WIDTH - COVER_WIDTH - 24);

        Label meta = new Label(meta(anime));
        meta.getStyleClass().add("suggestion-meta");

        VBox text = new VBox(2, title, meta);
        text.setAlignment(Pos.CENTER_LEFT);

        HBox row = new HBox(12, cover, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPrefWidth(POPUP_WIDTH);
        return row;
    }

    // "TV · 2023", or whichever part AniList knows
    private static String meta(Anime anime) {
        String type = anime.getType();
        String year = anime.getYear();
        if (type != null && year != null) {
            return type + " · " + year;
        }
        return type != null ? type : (year != null ? year : "");
    }
}
