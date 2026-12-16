package com.otakuhub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import com.otakuhub.model.AnimePage;

class PagedLoaderTest {

    private static AnimePage page(int number, boolean hasNext) {
        return new AnimePage(List.of(), number, hasNext);
    }

    @Test
    void firstCallReturnsPageOne() {
        PagedLoader loader = new PagedLoader();
        loader.reset();

        assertEquals(OptionalInt.of(1), loader.nextPageToLoad());
        assertTrue(loader.isLoading());
    }

    @Test
    void noSecondLoadWhileLoading() {
        PagedLoader loader = new PagedLoader();
        loader.reset();
        loader.nextPageToLoad();

        assertEquals(OptionalInt.empty(), loader.nextPageToLoad());
    }

    @Test
    void completeAdvancesPage() {
        PagedLoader loader = new PagedLoader();
        long generation = loader.reset();
        loader.nextPageToLoad();

        assertTrue(loader.complete(generation, page(1, true)));
        assertFalse(loader.isLoading());
        assertEquals(OptionalInt.of(2), loader.nextPageToLoad());
    }

    @Test
    void stopsAfterLastPage() {
        PagedLoader loader = new PagedLoader();
        long generation = loader.reset();
        loader.nextPageToLoad();
        loader.complete(generation, page(1, false));

        assertFalse(loader.hasMore());
        assertEquals(OptionalInt.empty(), loader.nextPageToLoad());
    }

    // Filters changed while page 1 of the old filters was loading
    @Test
    void staleResultIsDropped() {
        PagedLoader loader = new PagedLoader();
        long old = loader.reset();
        loader.nextPageToLoad();

        long current = loader.reset();
        loader.nextPageToLoad();

        assertFalse(loader.complete(old, page(1, true)));
        assertTrue(loader.isLoading());
        assertTrue(loader.complete(current, page(1, true)));
    }

    @Test
    void failAllowsRetrySamePage() {
        PagedLoader loader = new PagedLoader();
        long generation = loader.reset();
        loader.nextPageToLoad();

        loader.fail(generation);

        assertFalse(loader.isLoading());
        assertEquals(OptionalInt.of(1), loader.nextPageToLoad());
    }

    @Test
    void staleFailureIsIgnored() {
        PagedLoader loader = new PagedLoader();
        long old = loader.reset();
        loader.nextPageToLoad();
        loader.reset();
        loader.nextPageToLoad();

        loader.fail(old);

        assertTrue(loader.isLoading());
    }
}
