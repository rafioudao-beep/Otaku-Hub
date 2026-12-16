package com.otakuhub.controller;

import java.util.List;
import java.util.function.Consumer;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import org.kordamp.ikonli.javafx.FontIcon;

import com.otakuhub.model.Anime;
import com.otakuhub.model.FeaturedAnime;
import com.otakuhub.util.ApiDataCleaner;

/** Home banner: trending anime shown one after the other, every 7 seconds, with dots to pick one. */
final class FeaturedBanner extends StackPane {

    private static final Duration SLIDE_TIME = Duration.seconds(7);
    private static final Duration FADE_TIME = Duration.millis(300);
    private static final double HEIGHT = 360;
    private static final int MAX_GENRES = 3;

    private final List<FeaturedAnime> slides;
    private final Consumer<Anime> openDetails;

    private final Region picture = new Region();
    private final VBox text = new VBox(12);
    private final HBox dots = new HBox(8);
    private final Timeline autoplay;

    private int current;

    FeaturedBanner(List<FeaturedAnime> slides, Consumer<Anime> openDetails) {
        this.slides = List.copyOf(slides);
        this.openDetails = openDetails;

        autoplay = new Timeline(new KeyFrame(SLIDE_TIME, e -> select((current + 1) % this.slides.size())));
        autoplay.setCycleCount(Animation.INDEFINITE);

        getStyleClass().add("home-banner");
        setMinHeight(HEIGHT);
        setPrefHeight(HEIGHT);
        setMaxHeight(HEIGHT);

        Rectangle clip = new Rectangle();
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        Region shade = new Region();
        shade.getStyleClass().add("home-banner-shade");

        text.getStyleClass().add("home-banner-text");
        text.setAlignment(Pos.BOTTOM_LEFT);
        text.setMaxWidth(560);
        StackPane.setAlignment(text, Pos.BOTTOM_LEFT);

        dots.getStyleClass().add("home-banner-dots");
        dots.setAlignment(Pos.BOTTOM_RIGHT);
        dots.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(dots, Pos.BOTTOM_RIGHT);

        for (int i = 0; i < this.slides.size(); i++) {
            int index = i;
            Button dot = new Button();
            dot.getStyleClass().add("home-banner-dot");
            dot.setOnAction(e -> {
                select(index);
                autoplay.playFromStart();
            });
            dots.getChildren().add(dot);
        }

        getChildren().addAll(picture, shade, text, dots);

        // Rotate only while the banner is on screen
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                autoplay.stop();
            } else if (this.slides.size() > 1) {
                autoplay.play();
            }
        });

        show(0);
    }

    /** True while the slides rotate (for checks). */
    boolean isRotating() {
        return autoplay.getStatus() == Animation.Status.RUNNING;
    }

    private void select(int index) {
        if (index == current) {
            return;
        }
        FadeTransition fade = new FadeTransition(FADE_TIME, this);
        fade.setFromValue(0.6);
        fade.setToValue(1);
        show(index);
        fade.play();
    }

    private void show(int index) {

        current = index;
        FeaturedAnime slide = slides.get(index);
        Anime anime = slide.anime();

        // "cover": fill the banner and crop what does not fit
        Image image = new Image(slide.bannerUrl(), true);
        picture.setBackground(new Background(new BackgroundImage(image, BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
                new BackgroundSize(100, 100, true, true, false, true))));

        Label title = new Label(anime.getTitle());
        title.getStyleClass().add("home-banner-title");
        title.setWrapText(true);

        HBox meta = new HBox(8);
        meta.setAlignment(Pos.CENTER_LEFT);
        if (anime.getScore() > 0) {
            FontIcon star = new FontIcon("fas-star");
            star.getStyleClass().add("home-banner-star");
            Label score = new Label(String.valueOf(anime.getScore()), star);
            score.getStyleClass().add("home-banner-score");
            meta.getChildren().add(score);
        }
        for (String genre : slide.genres().stream().limit(MAX_GENRES).toList()) {
            Label chip = new Label(genre);
            chip.getStyleClass().add("chip");
            meta.getChildren().add(chip);
        }

        Label synopsis = new Label(ApiDataCleaner.cleanSynopsis(slide.synopsis()).replace('\n', ' '));
        synopsis.getStyleClass().add("home-banner-synopsis");
        synopsis.setWrapText(true);
        // Two lines at most
        synopsis.setMaxHeight(48);

        FontIcon arrow = new FontIcon("fas-arrow-right");
        arrow.getStyleClass().add("home-banner-button-icon");
        Button details = new Button("View details", arrow);
        details.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        details.getStyleClass().add("home-banner-button");
        details.setOnAction(e -> openDetails.accept(anime));

        text.getChildren().setAll(title, meta, synopsis, details);

        for (int i = 0; i < dots.getChildren().size(); i++) {
            dots.getChildren().get(i).getStyleClass().remove("active");
        }
        dots.getChildren().get(index).getStyleClass().add("active");
    }
}
