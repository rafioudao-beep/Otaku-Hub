package com.otakuhub;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
public class Main extends Application {

    @Override
    public void start(Stage stage) throws IOException {

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/otakuhub/view/home.fxml"));

        Parent root = loader.load();

        Scene scene = new Scene(root, 1000, 600);

        // Font.loadFont(
        //     getClass().getResource("/fonts/Poppins-Regular.ttf").toExternalForm(),
        //     14
        // );


        // Add a stylesheet to the scene
        scene.getStylesheets().add(
            getClass().getResource("/com/otakuhub/styles/home.css").toExternalForm());

        stage.setTitle("Otaku-Hub");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
