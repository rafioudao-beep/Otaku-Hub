package com.otakuhub;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {

    private static final double DEFAULT_WIDTH = 1280;
    private static final double DEFAULT_HEIGHT = 800;
    private static final double MIN_WIDTH = 960;
    private static final double MIN_HEIGHT = 600;

    private static final int[] ICON_SIZES = {32, 64, 128, 256};

    @Override
    public void start(Stage stage) throws IOException {

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/otakuhub/view/home.fxml"));

        Parent root = loader.load();

        Scene scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT);

        // Add a stylesheet to the scene
        scene.getStylesheets().add(
            getClass().getResource("/com/otakuhub/styles/home.css").toExternalForm());

        for (int size : ICON_SIZES) {
            stage.getIcons().add(new Image(getClass().getResourceAsStream(
                    "/com/otakuhub/images/app-icon-" + size + ".png")));
        }

        stage.setTitle("Otaku-Hub");
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
