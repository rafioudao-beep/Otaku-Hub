package com.otakuhub.navigation;

import javafx.animation.FadeTransition;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Shows one view at a time in the main area, keeps a back-stack and fades views in.
 * The home view is kept for the whole session, so it keeps its state (scroll, loaded rows).
 */
public final class Navigator {

    private static final Duration FADE_DURATION = Duration.millis(180);

    private final StackPane container;
    private final NavigationHistory<Parent> history;

    private final ReadOnlyObjectWrapper<Parent> currentView = new ReadOnlyObjectWrapper<>();

    private FadeTransition transition;

    public Navigator(StackPane container, Parent homeView) {
        this.container = container;
        this.history = new NavigationHistory<>(homeView);
        container.getChildren().setAll(homeView);
        currentView.set(homeView);
    }

    /** Open a view on top of the current one. */
    public void show(Parent view) {
        if (history.push(view)) {
            display(view);
        }
    }

    /** Open a top-level section (Movies, Season, results): forget the views opened since home, one fade. */
    public void showSection(Parent view) {
        if (history.current() != view) {
            display(history.resetTo(view));
        }
    }

    /** The view on screen, e.g. to highlight the matching top-bar button. */
    public ReadOnlyObjectProperty<Parent> currentView() {
        return currentView.getReadOnlyProperty();
    }

    /** Return to the previous view; does nothing on the home view. */
    public void back() {
        history.back().ifPresent(this::display);
    }

    /** Return to the home view and forget the views opened since. */
    public void home() {
        Parent before = history.current();
        Parent root = history.home();

        if (root != before) {
            display(root);
        }
    }

    private void display(Parent view) {

        // A view requested during a fade: end the running fade first
        if (transition != null) {
            transition.stop();
            transition.getNode().setOpacity(1);
        }

        view.setOpacity(0);
        container.getChildren().setAll(view);
        currentView.set(view);

        FadeTransition fade = new FadeTransition(FADE_DURATION, view);
        fade.setToValue(1);
        fade.setOnFinished(e -> transition = null);
        transition = fade;
        fade.play();
    }
}
