package com.otakuhub.model;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The user's list and its rules. Every change is passed to onChange (which saves it)
 * and then to the listeners (which refresh the screens). Used on the JavaFX thread only.
 */
public class MyList {

    private final Map<Integer, ListEntry> entries = new LinkedHashMap<>();
    private final Clock clock;
    private final Consumer<List<ListEntry>> onChange;
    private final List<Runnable> listeners = new ArrayList<>();

    public MyList(List<ListEntry> initial, Clock clock, Consumer<List<ListEntry>> onChange) {
        this.clock = clock;
        this.onChange = onChange;
        for (ListEntry entry : initial) {
            entries.put(entry.animeId(), entry);
        }
    }

    public Optional<ListEntry> get(int animeId) {
        return Optional.ofNullable(entries.get(animeId));
    }

    /** Add the anime, or move it to another status. Completed sets the progress to the total. */
    public void put(Anime anime, ListStatus status) {

        ListEntry current = entries.get(anime.getId());
        int total = anime.getEpisodes() > 0 ? anime.getEpisodes()
                : current == null ? 0 : current.totalEpisodes();
        int progress = current == null ? 0 : current.progress();

        if (status == ListStatus.COMPLETED && total > 0) {
            progress = total;
        }

        ListEntry entry = current == null
                ? new ListEntry(anime.getId(), anime.getTitle(), anime.getImageUrl(), total, status, progress, now())
                : current.with(status, progress, total, now());

        store(entry);
    }

    /** One more episode watched; the last one completes the anime. */
    public void increment(int animeId) {
        ListEntry entry = entries.get(animeId);
        if (entry == null || (entry.totalEpisodes() > 0 && entry.progress() >= entry.totalEpisodes())) {
            return;
        }

        int progress = entry.progress() + 1;
        boolean finished = entry.totalEpisodes() > 0 && progress == entry.totalEpisodes();
        store(entry.with(finished ? ListStatus.COMPLETED : entry.status(), progress, entry.totalEpisodes(), now()));
    }

    public void decrement(int animeId) {
        ListEntry entry = entries.get(animeId);
        if (entry == null || entry.progress() == 0) {
            return;
        }
        store(entry.with(entry.status(), entry.progress() - 1, entry.totalEpisodes(), now()));
    }

    public void remove(int animeId) {
        if (entries.remove(animeId) != null) {
            changed();
        }
    }

    /** A series still airing gets its episode count later; keeps the entry's date. */
    public void updateTotal(int animeId, int total) {
        ListEntry entry = entries.get(animeId);
        if (entry == null || total <= 0 || entry.totalEpisodes() == total) {
            return;
        }
        entries.put(animeId, entry.with(entry.status(), Math.min(entry.progress(), total), total, entry.updatedAt()));
        changed();
    }

    /** Entries of one status, most recently changed first. */
    public List<ListEntry> byStatus(ListStatus status) {
        return entries.values().stream()
                .filter(entry -> entry.status() == status)
                .sorted(Comparator.comparingLong(ListEntry::updatedAt).reversed())
                .toList();
    }

    public int count(ListStatus status) {
        return (int) entries.values().stream().filter(entry -> entry.status() == status).count();
    }

    public List<ListEntry> entries() {
        return List.copyOf(entries.values());
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    private void store(ListEntry entry) {
        entries.put(entry.animeId(), entry);
        changed();
    }

    private void changed() {
        onChange.accept(entries());
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }

    private long now() {
        return clock.millis();
    }
}
