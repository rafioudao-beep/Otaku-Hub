package com.otakuhub.util;

import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;

public class SkeletonLoader {
 
    
    public static VBox createSkeletonCard() {

        Region image = new Region();
        image.setPrefSize(180, 250);
        image.getStyleClass().add("skeleton");

        Region title = new Region();
        title.setPrefSize(120, 10);
        title.getStyleClass().add("skeleton");

        VBox card = new VBox(5, image, title);
        card.getStyleClass().add("anime-card");

        return card;
    }

}
