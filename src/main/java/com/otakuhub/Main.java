package com.otakuhub;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import com.otakuhub.util.LinkOpener;

import java.io.IOException;
import java.io.InputStream;

public class Main extends Application {

    private static final double DEFAULT_WIDTH = 1280;
    private static final double DEFAULT_HEIGHT = 800;
    private static final double MIN_WIDTH = 960;
    private static final double MIN_HEIGHT = 600;

    private static final int[] ICON_SIZES = {32, 64, 128, 256};

    private static final String[] FONT_FILES = {
        "Poppins-Regular.ttf", "Poppins-Medium.ttf", "Poppins-SemiBold.ttf", "Poppins-Bold.ttf"
    };

    // Loaded in this order: later sheets refine earlier ones
    private static final String[] STYLESHEETS = {
        "base.css", "components.css", "home.css", "details.css", "browse.css", "mylist.css"
    };

    private static final System.Logger LOGGER = System.getLogger(Main.class.getName());

    @Override
    public void start(Stage stage) throws IOException {

        loadFonts();
        LinkOpener.setHostServices(getHostServices());

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/otakuhub/view/home.fxml"));

        Parent root = loader.load();

        Scene scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT);

        for (String stylesheet : STYLESHEETS) {
            scene.getStylesheets().add(
                getClass().getResource("/com/otakuhub/styles/" + stylesheet).toExternalForm());
        }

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

    // Fonts must be registered before CSS refers to them by family name
    private void loadFonts() {
        for (String file : FONT_FILES) {
            try (InputStream in = getClass().getResourceAsStream("/com/otakuhub/fonts/" + file)) {
                if (in == null || Font.loadFont(in, 14) == null) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not load font {0}", file);
                }
            } catch (IOException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Could not read font " + file, e);
            }
        }
    }

    public static void main(String[] args) {
        launch();
    }
}
