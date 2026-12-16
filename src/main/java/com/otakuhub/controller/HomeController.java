package com.otakuhub.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.otakuhub.model.SeasonRef;
import com.otakuhub.navigation.Navigator;

/** Main window: top bar (search, sections) plus the area where the Navigator shows views. */
public class HomeController {

    private static final String ACTIVE_CLASS = "nav-active";

    // Marks a search results view: no top-bar section is highlighted on it
    private static final String RESULTS_VIEW_KEY = "otakuhub.results";

    @FXML private HBox topBar;
    @FXML private StackPane stackContainer;
    @FXML private TextField searchField;
    @FXML private Button homeButton;
    @FXML private Button moviesButton;
    @FXML private Button seasonButton;
    @FXML private Button myListButton;

    private Navigator navigator;
    private Parent homeView;

    // Created on first visit, then kept with their filters and scroll position
    private Parent moviesView;
    private Parent seasonView;
    private Parent myListView;

    public void initialize() {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/HomeContent.fxml"));

        try {
            homeView = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load the home view", e);
        }

        navigator = new Navigator(stackContainer, homeView);

        HomeContentController controller = loader.getController();
        controller.setNavigator(navigator);
        controller.setOpenResults(this::showPreset);

        new SearchBox(searchField, navigator, this::showResults);

        navigator.currentView().addListener((obs, oldView, newView) -> highlightSection(newView));
    }

    @FXML
    private void goHome(ActionEvent event) {
        navigator.home();
    }

    @FXML
    private void showMovies(ActionEvent event) {
        if (moviesView == null) {
            moviesView = loadBrowse(BrowsePreset.movies());
        }
        navigator.showSection(moviesView);
    }

    @FXML
    private void showMyList(ActionEvent event) {
        if (myListView == null) {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/otakuhub/view/MyList.fxml"));
            try {
                myListView = loader.load();
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot load the My list view", e);
            }
            MyListController controller = loader.getController();
            controller.setNavigator(navigator);
        }
        navigator.showSection(myListView);
    }

    @FXML
    private void showSeason(ActionEvent event) {
        if (seasonView == null) {
            seasonView = loadBrowse(BrowsePreset.season(SeasonRef.of(LocalDate.now())));
        }
        navigator.showSection(seasonView);
    }

    private void showResults(String text) {
        showPreset(BrowsePreset.search(text));
    }

    // A results page that is not a top bar section (search, a home row's "See more")
    private void showPreset(BrowsePreset preset) {
        Parent resultsView = loadBrowse(preset);
        resultsView.getProperties().put(RESULTS_VIEW_KEY, Boolean.TRUE);
        navigator.showSection(resultsView);
    }

    private Parent loadBrowse(BrowsePreset preset) {

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/otakuhub/view/Browse.fxml"));

        Parent view;
        try {
            view = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load the results view", e);
        }

        BrowseController controller = loader.getController();
        controller.configure(preset, navigator);
        return view;
    }

    // Details pages keep the highlight of the section they were opened from
    private void highlightSection(Parent view) {

        Map<Parent, Button> sections = new java.util.HashMap<>();
        sections.put(homeView, homeButton);
        if (moviesView != null) {
            sections.put(moviesView, moviesButton);
        }
        if (seasonView != null) {
            sections.put(seasonView, seasonButton);
        }
        if (myListView != null) {
            sections.put(myListView, myListButton);
        }

        Button active = sections.get(view);
        boolean isResults = view.getProperties().containsKey(RESULTS_VIEW_KEY);

        if (active == null && !isResults) {
            return;
        }

        for (Button button : List.of(homeButton, moviesButton, seasonButton, myListButton)) {
            button.getStyleClass().remove(ACTIVE_CLASS);
        }
        if (active != null) {
            active.getStyleClass().add(ACTIVE_CLASS);
        }
    }
}
