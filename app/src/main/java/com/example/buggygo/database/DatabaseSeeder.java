package com.example.buggygo.database;

import java.util.ArrayList;
import java.util.List;

/** Seeds the exact Buggy 1 timetable supplied by UTAR, effective 12 Oct–31 Dec 2026. */
public final class DatabaseSeeder {
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
    private static final String[] STOPS = {
            "Block B", "Block D", "East Gate", "Block F", "Block L", "Block N", "Sport Complex Car Park"
    };

    // Rows are Trip 1–21; columns follow STOPS. A null cell means no service at that stop.
    private static final String[][] TIMES = {
            {null, null, "07:30", "07:32", null, "07:36", null},
            {null, null, "07:40", null, null, null, null},
            {"07:45", "07:47", null, "08:00", "08:03", "08:07", "08:10"},
            {"08:47", "08:49", "08:52", "08:54", "08:58", "09:02", "09:05"},
            {"09:28", "09:30", "09:32", "09:34", "09:38", "09:42", "09:45"},
            {"09:49", "09:51", "09:53", "09:55", "09:58", "10:02", "10:05"},
            {"10:09", "10:11", "10:13", "10:15", "10:18", "10:22", "10:25"},
            {"10:29", "10:31", "10:34", "10:37", "10:40", "10:43", "10:46"},
            {"10:53", "10:55", "10:57", "10:59", "11:02", "11:05", "11:08"},
            {"11:15", "11:18", "11:20", "11:22", "11:25", "11:29", "11:32"},
            {"11:47", "11:49", "11:50", "11:51", "11:54", "11:57", "12:00"},
            {"13:16", "13:18", "13:20", "13:23", "13:26", "13:30", "13:33"},
            {"13:40", "13:42", "13:44", "13:47", "13:50", "13:54", "13:57"},
            {"14:01", "14:03", "14:05", "14:08", "14:11", "14:15", "14:18"},
            {"14:30", "14:32", "14:34", "14:37", "14:40", "14:44", "14:47"},
            {"14:50", "14:52", "14:54", "14:57", "15:00", "15:04", "15:07"},
            {"15:10", "15:12", "15:14", "15:17", "15:20", "15:24", "15:27"},
            {"15:30", "15:32", "15:34", "15:37", "15:40", null, null},
            {"16:00", "16:02", "16:04", "16:07", "16:10", "16:14", "16:17"},
            {"16:30", "16:34", "16:38", "16:42", "16:46", "16:50", "16:54"},
            {"17:00", "17:02", "17:04", "17:07", "17:10", "17:15", "17:18"}
    };

    private DatabaseSeeder() {}

    public static void seedIfEmpty(BuggyTripDao dao) {
        if (dao.getTripCount() > 0) return;
        List<BuggyTrip> trips = new ArrayList<>();
        for (String day : DAYS) {
            for (int trip = 0; trip < TIMES.length; trip++) {
                // Official note: Trips 12–14 do not operate on Fridays.
                if ("Friday".equals(day) && trip >= 11 && trip <= 13) continue;
                for (int stop = 0; stop < STOPS.length; stop++) {
                    String value = TIMES[trip][stop];
                    if (value == null) continue;
                    String[] parts = value.split(":");
                    trips.add(new BuggyTrip(STOPS[stop], day, trip + 1,
                            Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
                }
            }
        }
        dao.insertAll(trips);
    }
}
