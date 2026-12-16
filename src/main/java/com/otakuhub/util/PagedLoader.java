package com.otakuhub.util;

import java.util.OptionalInt;

import com.otakuhub.model.AnimePage;

/**
 * Paging state of a results grid, kept free of JavaFX so it can be tested.
 * One page loads at a time; reset() starts a new generation, and results or
 * failures from an older generation (old filters) are ignored.
 */
public final class PagedLoader {

    private long generation;
    private int lastLoadedPage;
    private boolean hasMore = true;
    private boolean loading;

    /** Start over from page 1 (new filters); returns the new generation. */
    public long reset() {
        generation++;
        lastLoadedPage = 0;
        hasMore = true;
        loading = false;
        return generation;
    }

    /** The page to load now, marked as loading; empty while a page loads or after the last one. */
    public OptionalInt nextPageToLoad() {
        if (loading || !hasMore) {
            return OptionalInt.empty();
        }
        loading = true;
        return OptionalInt.of(lastLoadedPage + 1);
    }

    /** Record a loaded page; returns false (and changes nothing) if it belongs to an older generation. */
    public boolean complete(long resultGeneration, AnimePage page) {
        if (resultGeneration != generation) {
            return false;
        }
        loading = false;
        lastLoadedPage = page.page();
        hasMore = page.hasNextPage();
        return true;
    }

    /** A load failed: the same page can be asked for again. */
    public void fail(long resultGeneration) {
        if (resultGeneration == generation) {
            loading = false;
        }
    }

    public boolean isLoading() {
        return loading;
    }

    public boolean hasMore() {
        return hasMore;
    }

    public long generation() {
        return generation;
    }

    /** Pages loaded so far in this generation (0 before the first one lands). */
    public int loadedPages() {
        return lastLoadedPage;
    }
}
