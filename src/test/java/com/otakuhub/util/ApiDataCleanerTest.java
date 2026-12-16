package com.otakuhub.util;

import static com.otakuhub.util.ApiDataCleaner.cleanSynopsis;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ApiDataCleanerTest {

    @Test
    void convertsBreaksAndStripsTags() {
        assertEquals("Line one\nLine two italic", cleanSynopsis("Line one<br><br>\nLine two <i>italic</i>"));
    }

    @Test
    void decodesEntitiesAndDropsSourceCredit() {
        assertEquals("Tom & Jerry's \"show\"",
                cleanSynopsis("Tom &amp; Jerry&#039;s &quot;show&quot; (Source: Crunchyroll)"));
    }

    @Test
    void nullGivesEmptyString() {
        assertEquals("", cleanSynopsis(null));
    }
}
