package com.otakuhub.util;

/** Chooses the badge style for an airing status, as AnimeService formats it ("Not Yet Released"). */
public final class StatusBadge {

    public static final String BASE_STYLE_CLASS = "badge";

    private StatusBadge() {
    }

    public static String styleClassFor(String status) {
        if (status == null) {
            return "badge-other";
        }

        return switch (status) {
            case "Releasing" -> "badge-releasing";
            case "Finished" -> "badge-finished";
            case "Not Yet Released" -> "badge-upcoming";
            default -> "badge-other";
        };
    }
}
