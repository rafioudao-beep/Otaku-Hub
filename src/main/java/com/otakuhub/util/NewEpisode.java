package com.otakuhub.util;

/** Whether a series in the list has an episode out that the user has not watched yet. */
public final class NewEpisode {

    private NewEpisode() {
    }

    /**
     * Episodes already out: those before the next one to air, or all of them once the series
     * is finished. -1 when AniList does not tell.
     */
    public static int airedEpisodes(Integer nextEpisode, String status, int totalEpisodes) {
        if (nextEpisode != null) {
            return nextEpisode - 1;
        }
        if ("FINISHED".equals(status) && totalEpisodes > 0) {
            return totalEpisodes;
        }
        return -1;
    }

    public static boolean hasNew(int airedEpisodes, int progress) {
        return airedEpisodes > progress;
    }
}
