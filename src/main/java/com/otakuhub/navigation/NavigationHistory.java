package com.otakuhub.navigation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Back-stack of visited entries, independent of JavaFX so it can be unit-tested.
 * The root entry (the home view) is never removed.
 */
public final class NavigationHistory<T> {

    private final Deque<T> entries = new ArrayDeque<>();

    public NavigationHistory(T root) {
        entries.push(root);
    }

    /** Add an entry on top; returns false (and does nothing) if it is already the current one. */
    public boolean push(T entry) {
        if (entries.peek() == entry) {
            return false;
        }
        entries.push(entry);
        return true;
    }

    /** Drop the current entry and return the new current one; empty when already at the root. */
    public Optional<T> back() {
        if (entries.size() == 1) {
            return Optional.empty();
        }
        entries.pop();
        return Optional.of(entries.peek());
    }

    /** Drop every entry above the root and return the root. */
    public T home() {
        while (entries.size() > 1) {
            entries.pop();
        }
        return entries.peek();
    }

    /** Go to a top-level section: drop every entry above the root, then add the section unless it is the root. */
    public T resetTo(T entry) {
        home();
        push(entry);
        return entry;
    }

    public T current() {
        return entries.peek();
    }

    public int size() {
        return entries.size();
    }
}
