package com.example.buggygo.database;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Column order of the published timetable, also used by the numbered map markers. */
public final class CampusStops {
    public static final List<String> ROUTE_ORDER = Collections.unmodifiableList(Arrays.asList(
            "Block B", "Block D", "East Gate", "Block F", "Block L", "Block N", "Sport Complex Car Park"));

    private CampusStops() {}

    public static String canonicalName(String name) {
        if (name == null) return null;
        String trimmed = name.trim();
        if ("Sports Complex Car Park".equalsIgnoreCase(trimmed)) return "Sport Complex Car Park";
        for (String stop : ROUTE_ORDER) {
            if (stop.equalsIgnoreCase(trimmed)) return stop;
        }
        return trimmed;
    }
}
