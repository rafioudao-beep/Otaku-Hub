package com.otakuhub.model;

/** Where an anime sits in the user's list. */
public enum ListStatus {
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to watch"),
    COMPLETED("Completed"),
    DROPPED("Dropped");

    private final String label;

    ListStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
