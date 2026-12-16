package com.otakuhub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.otakuhub.model.ListEntry;
import com.otakuhub.model.ListStatus;

class MyListStoreTest {

    @TempDir
    Path dir;

    private static final ListEntry FRIEREN = new ListEntry(154587, "Frieren: Beyond Journey’s End",
            "https://img/frieren.jpg", 28, ListStatus.WATCHING, 5, 1_797_000_000_000L);

    @Test
    void roundTrip() throws IOException {
        MyListStore store = new MyListStore(dir.resolve("my-list.json"));
        ListEntry planned = new ListEntry(1, "Plan", "https://img/1.jpg", 0, ListStatus.PLAN_TO_WATCH, 0, 5L);

        store.save(List.of(FRIEREN, planned));
        MyListStore.LoadResult result = store.load();

        assertEquals(List.of(FRIEREN, planned), result.entries());
        assertNull(result.warning());
    }

    @Test
    void missingFileGivesEmptyListWithoutWarning() {
        MyListStore.LoadResult result = new MyListStore(dir.resolve("my-list.json")).load();

        assertTrue(result.entries().isEmpty());
        assertNull(result.warning());
    }

    @Test
    void saveCreatesDirectoryAndLeavesNoTempFile() throws IOException {
        Path file = dir.resolve("otakuhub").resolve("my-list.json");

        new MyListStore(file).save(List.of(FRIEREN));

        assertTrue(Files.exists(file));
        try (Stream<Path> files = Files.list(file.getParent())) {
            assertEquals(List.of(file), files.toList());
        }
    }

    @Test
    void corruptFileIsKeptAside() throws IOException {
        Path file = dir.resolve("my-list.json");
        Files.writeString(file, "{\"version\": 1, \"entries\": [{\"animeId\": ");

        MyListStore.LoadResult result = new MyListStore(file).load();

        assertTrue(result.entries().isEmpty());
        assertNotNull(result.warning());
        assertTrue(Files.notExists(file));
        try (Stream<Path> files = Files.list(dir)) {
            Path kept = files.filter(p -> p.getFileName().toString().startsWith("my-list.json.corrupt-"))
                    .findFirst().orElseThrow();
            assertTrue(Files.readString(kept).startsWith("{\"version\": 1"));
        }
    }

    @Test
    void unknownVersionIsKeptAside() throws IOException {
        Path file = dir.resolve("my-list.json");
        Files.writeString(file, "{\"version\": 2, \"entries\": []}");

        MyListStore.LoadResult result = new MyListStore(file).load();

        assertNotNull(result.warning());
        assertTrue(Files.notExists(file));
    }

    @Test
    void badEntryIsKeptAsideToo() throws IOException {
        Path file = dir.resolve("my-list.json");
        Files.writeString(file, "{\"version\": 1, \"entries\": [{\"animeId\": 1, \"status\": \"LOST\"}]}");

        MyListStore.LoadResult result = new MyListStore(file).load();

        assertTrue(result.entries().isEmpty());
        assertNotNull(result.warning());
    }
}
