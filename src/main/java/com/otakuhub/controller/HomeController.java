package com.otakuhub.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.io.UncheckedIOException;

import com.otakuhub.navigation.Navigator;

/** Main window: top bar plus the area where the Navigator shows views. */
public class HomeController {

    @FXML private HBox topBar;
    @FXML private StackPane stackContainer;

    private Navigator navigator;

    public void initialize() {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/HomeContent.fxml"));

        Parent homeContentView;

        try {
            homeContentView = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load the home view", e);
        }

        navigator = new Navigator(stackContainer, homeContentView);

        HomeContentController controller = loader.getController();
        controller.setNavigator(navigator);

        // Features of later steps are shown disabled, with a hint
        for (Node node : topBar.lookupAll(".coming-soon")) {
            Tooltip.install(node, new Tooltip("Coming soon"));
        }
    }

    @FXML
    private void goHome(ActionEvent event) {
        navigator.home();
    }

}
