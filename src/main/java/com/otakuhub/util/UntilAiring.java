package com.otakuhub.util;

import java.time.Duration;

/** Short countdown text for the next episode: "2d 4h", "5h 12m", "12m" or "soon". */
public final class UntilAiring {

    private UntilAiring() {
    }

    public static String format(Duration remaining) {

        if (remaining.toMinutes() < 1) {
            return "soon";
        }

        long days = remaining.toDays();
        long hours = remaining.toHoursPart();
        long minutes = remaining.toMinutesPart();

        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }
}
