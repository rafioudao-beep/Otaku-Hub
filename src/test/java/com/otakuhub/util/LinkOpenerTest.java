package com.otakuhub.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LinkOpenerTest {

    @Test
    void acceptsHttpsLinks() {
        assertTrue(LinkOpener.isSafe("https://www.crunchyroll.com/series/GG5H5XQX4"));
        assertTrue(LinkOpener.isSafe("https://www.youtube.com/watch?v=tR8YH0G67Rk&t=3"));
    }

    @Test
    void refusesEverythingElse() {
        assertFalse(LinkOpener.isSafe(null));
        assertFalse(LinkOpener.isSafe(""));
        assertFalse(LinkOpener.isSafe("http://example.com"));
        assertFalse(LinkOpener.isSafe("javascript:alert(1)"));
        assertFalse(LinkOpener.isSafe("file:///etc/passwd"));
        assertFalse(LinkOpener.isSafe("https:///no-host"));
        assertFalse(LinkOpener.isSafe("https://exa mple.com"));
        assertFalse(LinkOpener.isSafe("-https://looks-like-an-option.com"));
    }
}
