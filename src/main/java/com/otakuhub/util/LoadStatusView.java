package com.otakuhub.util;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.javafx.FontIcon;

/** Placeholders shown in an anime row when there is nothing to display. */
public class LoadStatusView {

    private static final double ERROR_BOX_WIDTH = 560;

    // Error message with a button that restarts the load
    public static VBox createError(String message, Runnable onRetry) {

        FontIcon icon = new FontIcon("fas-exclamation-triangle");
        icon.getStyleClass().add("load-error-icon");

        Label label = new Label(message, icon);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        label.getStyleClass().add("load-error-message");

        Button retryButton = new Button("Retry");
        retryButton.getStyleClass().add("retry-btn");
        retryButton.setOnAction(e -> onRetry.run());

        VBox box = new VBox(15, label, retryButton);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinHeight(120);
        // A fixed width lets the row compute the wrapped height of the message
        box.setPrefWidth(ERROR_BOX_WIDTH);
        box.setMaxWidth(ERROR_BOX_WIDTH);
        box.getStyleClass().add("load-error");

        return box;
    }

    // Neutral message for a successful load that returned nothing
    public static Label createEmpty(String message) {

        Label label = new Label(message);
        label.getStyleClass().add("load-empty-message");

        return label;
    }

}
