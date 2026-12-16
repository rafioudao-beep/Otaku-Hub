package com.otakuhub.controller;

import java.io.IOException;
import java.io.UncheckedIOException;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import com.otakuhub.model.Anime;
import com.otakuhub.navigation.Navigator;

/** Opens the details page of an anime (from a card or a search suggestion). */
final class DetailsPage {

    private DetailsPage() {
    }

    static void open(Anime anime, Navigator navigator) {

        FXMLLoader loader = new FXMLLoader(DetailsPage.class.getResource("/com/otakuhub/view/AnimeDetails.fxml"));

        Parent detailsView;
        try {
            detailsView = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load the details view", e);
        }

        AnimeDetailsController controller = loader.getController();
        controller.setNavigator(navigator);
        controller.setAnime(anime);

        navigator.show(detailsView);
    }
}
