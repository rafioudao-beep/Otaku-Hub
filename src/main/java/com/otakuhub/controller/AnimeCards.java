package com.otakuhub.controller;

import java.io.IOException;
import java.io.UncheckedIOException;

import javafx.fxml.FXMLLoader;
import javafx.scene.layout.VBox;

import com.otakuhub.model.Anime;
import com.otakuhub.navigation.Navigator;

/** Builds an anime card (AnimeCard.fxml) that opens its details page when clicked. */
final class AnimeCards {

    private AnimeCards() {
    }

    static VBox create(Anime anime, Navigator navigator) {

        FXMLLoader loader = new FXMLLoader(AnimeCards.class.getResource("/com/otakuhub/view/AnimeCard.fxml"));

        try {
            VBox card = loader.load();
            AnimeCardController controller = loader.getController();
            controller.setAnimeData(anime, navigator);
            return card;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load an anime card", e);
        }
    }
}
