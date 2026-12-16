package com.otakuhub.controller;

import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

public class HomeController {

    private Parent homeContentView;

    @FXML private StackPane stackContainer;

    public void initialize() {
        loadHomeContent();
        showHomeContent();
    }


    public void loadHomeContent() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/otakuhub/view/HomeContent.fxml"));

            homeContentView = loader.load();

            HomeContentController controller = loader.getController();
            controller.setHomeController(this);
        } 
        catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Method to display the HomeContent view
    public void showHomeContent() {
            stackContainer.getChildren().setAll(homeContentView);
    }


    // Getter for stackContainer to allow other controllers to switch views
    public StackPane getStackContainer() {
        return stackContainer;
    }

    
}
