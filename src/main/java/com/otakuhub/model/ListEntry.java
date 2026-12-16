package com.otakuhub.model;

/**
 * One anime in the user's list. Title and cover are copied so the list shows offline.
 * totalEpisodes is 0 when unknown; updatedAt is in epoch milliseconds.
 */
public record ListEntry(int animeId, String title, String imageUrl, int totalEpisodes,
        ListStatus status, int progress, long updatedAt) {

    ListEntry with(ListStatus newStatus, int newProgress, int newTotal, long now) {
        return new ListEntry(animeId, title, imageUrl, newTotal, newStatus, newProgress, now);
    }
}
