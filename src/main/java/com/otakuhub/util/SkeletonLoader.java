package com.otakuhub.util;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Placeholder cards shown while a row loads, with a light band sweeping across them. */
public final class SkeletonLoader {

    private static final double IMAGE_WIDTH = 180;
    private static final double IMAGE_HEIGHT = 250;
    private static final double SHIMMER_WIDTH = 90;
    private static final Duration SHIMMER_PERIOD = Duration.millis(1400);

    private SkeletonLoader() {
    }

    public static VBox createSkeletonCard() {

        VBox card = new VBox(8,
                shimmering(IMAGE_WIDTH, IMAGE_HEIGHT),
                shimmering(120, 12));

        return card;
    }

    private static StackPane shimmering(double width, double height) {

        Region base = new Region();
        base.setPrefSize(width, height);
        base.getStyleClass().add("skeleton");

        Region band = new Region();
        band.setManaged(false);
        band.resize(SHIMMER_WIDTH, height);
        band.getStyleClass().add("skeleton-shimmer");

        StackPane block = new StackPane(base, band);
        block.setMaxSize(width, height);
        block.setMinSize(width, height);

        Rectangle clip = new Rectangle(width, height);
        clip.setArcWidth(16);
        clip.setArcHeight(16);
        block.setClip(clip);

        Timeline sweep = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(band.translateXProperty(), -SHIMMER_WIDTH)),
                new KeyFrame(SHIMMER_PERIOD,
                        new KeyValue(band.translateXProperty(), width, Interpolator.EASE_BOTH)));
        sweep.setCycleCount(Animation.INDEFINITE);

        runWhileShowing(block, sweep);

        return block;
    }

    // Skeletons are thrown away once a row loads: the animation must not outlive them
    private static void runWhileShowing(Node node, Animation animation) {
        node.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                animation.stop();
            } else {
                animation.play();
            }
        });
    }
}
