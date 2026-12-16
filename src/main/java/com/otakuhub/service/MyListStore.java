package com.otakuhub.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otakuhub.model.ListEntry;
import com.otakuhub.model.ListStatus;
import com.otakuhub.model.MyList;

/**
 * Keeps the user's list in a JSON file. Writes go to a temporary file that then replaces the
 * old one, so an interrupted write never loses the list. A file that cannot be read is renamed
 * aside, never overwritten.
 */
public final class MyListStore {

    private static final System.Logger LOGGER = System.getLogger(MyListStore.class.getName());

    private static final int VERSION = 1;
    private static final String FILE_NAME = "my-list.json";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private static MyList shared;
    private static String sharedWarning;

    private final Path file;
    private final Clock clock;
    // Set when an unreadable file could not be moved aside: saving would destroy it
    private boolean saveBlocked;

    /** Entries read from the file, and a message for the user when the file could not be read. */
    public record LoadResult(List<ListEntry> entries, String warning) {
    }

    public MyListStore(Path file) {
        this(file, Clock.systemDefaultZone());
    }

    MyListStore(Path file, Clock clock) {
        this.file = file;
        this.clock = clock;
    }

    /** %APPDATA%\OtakuHub on Windows; $XDG_DATA_HOME/otakuhub or ~/.local/share/otakuhub elsewhere. */
    public static Path defaultFile() {

        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String appData = System.getenv("APPDATA");
        if (os.contains("win") && appData != null && !appData.isBlank()) {
            return Path.of(appData, "OtakuHub", FILE_NAME);
        }

        String xdg = System.getenv("XDG_DATA_HOME");
        Path base = xdg != null && !xdg.isBlank() && Path.of(xdg).isAbsolute()
                ? Path.of(xdg)
                : Path.of(System.getProperty("user.home"), ".local", "share");
        return base.resolve("otakuhub").resolve(FILE_NAME);
    }

    /** The list used by the whole app, loaded once; every change is saved. JavaFX thread only. */
    public static MyList shared() {
        if (shared == null) {
            MyListStore store = new MyListStore(defaultFile());
            LoadResult result = store.load();
            sharedWarning = result.warning();
            shared = new MyList(result.entries(), Clock.systemUTC(), entries -> {
                try {
                    store.save(entries);
                } catch (IOException e) {
                    LOGGER.log(System.Logger.Level.ERROR, "Could not save the list", e);
                }
            });
        }
        return shared;
    }

    /** The message to show when the list file could not be read at startup, or null. */
    public static String sharedWarning() {
        shared();
        return sharedWarning;
    }

    public LoadResult load() {

        if (Files.notExists(file)) {
            return new LoadResult(List.of(), null);
        }

        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            return new LoadResult(parse(text), null);

        } catch (IOException | RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Unreadable list file, keeping it aside", e);
            Path aside = keepAside();
            if (aside == null) {
                saveBlocked = true;
                return new LoadResult(List.of(), "Your saved list could not be read. It was left untouched at "
                        + file + ", and changes will not be saved until it is moved or fixed.");
            }
            return new LoadResult(List.of(), "Your saved list could not be read, so it starts empty."
                    + " A copy was kept as " + aside.getFileName() + ".");
        }
    }

    public void save(List<ListEntry> entries) throws IOException {

        if (saveBlocked) {
            throw new IOException("Not saving: the unreadable list file " + file + " could not be kept aside");
        }

        JsonArray array = new JsonArray();
        for (ListEntry entry : entries) {
            JsonObject object = new JsonObject();
            object.addProperty("animeId", entry.animeId());
            object.addProperty("title", entry.title());
            object.addProperty("imageUrl", entry.imageUrl());
            object.addProperty("totalEpisodes", entry.totalEpisodes());
            object.addProperty("status", entry.status().name());
            object.addProperty("progress", entry.progress());
            object.addProperty("updatedAt", entry.updatedAt());
            array.add(object);
        }

        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        root.add("entries", array);

        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), FILE_NAME, ".tmp");
        try {
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root),
                    StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // Any problem (bad JSON, unknown version, bad entry) throws, so the file is kept aside
    private static List<ListEntry> parse(String text) {

        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        if (root.get("version").getAsInt() != VERSION) {
            throw new IllegalStateException("Unknown list version " + root.get("version"));
        }

        List<ListEntry> entries = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("entries")) {
            JsonObject object = element.getAsJsonObject();
            int total = object.get("totalEpisodes").getAsInt();
            int progress = object.get("progress").getAsInt();
            if (total < 0 || progress < 0) {
                throw new IllegalStateException("Negative episode count");
            }
            entries.add(new ListEntry(
                    object.get("animeId").getAsInt(),
                    object.get("title").getAsString(),
                    object.get("imageUrl").getAsString(),
                    total,
                    ListStatus.valueOf(object.get("status").getAsString()),
                    progress,
                    object.get("updatedAt").getAsLong()));
        }
        return entries;
    }

    private Path keepAside() {
        Path aside = file.resolveSibling(FILE_NAME + ".corrupt-" + LocalDateTime.now(clock).format(STAMP));
        try {
            return Files.move(file, aside);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.ERROR, "Could not move the unreadable list aside", e);
            return null;
        }
    }
}
