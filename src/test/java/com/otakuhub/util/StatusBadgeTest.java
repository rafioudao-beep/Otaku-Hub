package com.otakuhub.util;

import static com.otakuhub.util.StatusBadge.styleClassFor;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StatusBadgeTest {

    @Test
    void mapsKnownStatuses() {
        assertEquals("badge-releasing", styleClassFor("Releasing"));
        assertEquals("badge-finished", styleClassFor("Finished"));
        assertEquals("badge-upcoming", styleClassFor("Not Yet Released"));
    }

    @Test
    void otherStatusesGetNeutralBadge() {
        assertEquals("badge-other", styleClassFor("Cancelled"));
        assertEquals("badge-other", styleClassFor("Hiatus"));
        assertEquals("badge-other", styleClassFor("Unknown"));
        assertEquals("badge-other", styleClassFor(null));
    }
}
