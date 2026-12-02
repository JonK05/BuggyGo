package com.example.buggygo.member3;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Buggy 1, October 2026 trimester teaching weeks. Empty cells have no scheduled time. */
public final class BuggySchedule {
    public static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kuala_Lumpur");
    public static final List<String> STOPS = Collections.unmodifiableList(Arrays.asList(
            "Block B", "Block D", "EAST GATE", "Block F", "Block L", "Block N", "Sport Complex Car Park"));

    // Columns follow STOPS. Values are the published 24-hour times in HHMM form.
    private static final int[][] TIMES = {
            {0, 0, 730, 732, 0, 736, 0},
            {0, 0, 740, 0, 0, 0, 0},
            {745, 747, 0, 800, 803, 807, 810},
            {847, 849, 852, 854, 858, 902, 905},
            {928, 930, 932, 934, 938, 942, 945},
            {949, 951, 953, 955, 958, 1002, 1005},
            {1009, 1011, 1013, 1015, 1018, 1022, 1025},
            {1029, 1031, 1034, 1037, 1040, 1043, 1046},
            {1053, 1055, 1057, 1059, 1102, 1105, 1108},
            {1115, 1118, 1120, 1122, 1125, 1129, 1132},
            {1147, 1149, 1150, 1151, 1154, 1157, 1200},
            {1316, 1318, 1320, 1323, 1326, 1330, 1333},
            {1340, 1342, 1344, 1347, 1350, 1354, 1357},
            {1401, 1403, 1405, 1408, 1411, 1415, 1418},
            {1430, 1432, 1434, 1437, 1440, 1444, 1447},
            {1450, 1452, 1454, 1457, 1500, 1504, 1507},
            {1510, 1512, 1514, 1517, 1520, 1524, 1527},
            {1530, 1532, 1534, 1537, 1540, 0, 0},
            {1600, 1602, 1604, 1607, 1610, 1614, 1617},
            {1630, 1634, 1638, 1642, 1646, 1650, 1654},
            {1700, 1702, 1704, 1707, 1710, 1715, 1718}
    };

    public static final class Journey {
        public final int trip;
        public final String from, to;
        public final LocalDate date;
        public final LocalTime boarding, arrival;
        private final int[] stopTimes;

        /** Dated Malaysia times for the selected trip; zero means the trip skips that stop. */
        public long[] scheduledMillis() {
            long[] times = new long[stopTimes.length];
            for (int i = 0; i < times.length; i++) {
                int hhmm = stopTimes[i];
                if (hhmm < 0 || hhmm > 2359 || hhmm % 100 >= 60) return new long[0];
                if (hhmm != 0) {
                    times[i] = date.atTime(hhmm / 100, hhmm % 100).atZone(CAMPUS_ZONE)
                            .toInstant().toEpochMilli();
                }
            }
            return times;
        }

        public long durationMinutes() {
            return Duration.between(boarding, arrival).toMinutes();
        }

        private Journey(int trip, int from, int to, LocalDate date, int[] row) {
            stopTimes = row.clone();
            int boarding = row[from];
            int arrival = row[to];
            this.trip = trip;
            this.from = STOPS.get(from);
            this.to = STOPS.get(to);
            this.date = date;
            this.boarding = LocalTime.of(boarding / 100, boarding % 100);
            this.arrival = LocalTime.of(arrival / 100, arrival % 100);
        }
    }

    public static boolean covers(LocalDate date) {
        return !date.isBefore(LocalDate.of(2026, 10, 12)) && !date.isAfter(LocalDate.of(2026, 12, 31));
    }

    public static Journey next(String origin, String destination, LocalDateTime campusTime) {
        return next(origin, destination, campusTime, TIMES);
    }

    /**
     * Accepts this trimester's timetable from another source. Row 0 is Trip 1,
     * columns follow STOPS, and 0 means no service. Other cells are valid HHMM times.
     * Keep the published trip order; a missing trip may have a null row.
     */
    public static Journey next(String origin, String destination, LocalDateTime campusTime, int[][] tripTimes) {
        if (campusTime == null || tripTimes == null) return null;
        int from = STOPS.indexOf(origin);
        int to = STOPS.indexOf(destination);
        DayOfWeek day = campusTime.getDayOfWeek();
        if (from < 0 || to <= from || !covers(campusTime.toLocalDate()) || day.getValue() > 5) return null;

        int earliest = campusTime.getHour() * 100 + campusTime.getMinute();
        for (int i = 0; i < tripTimes.length; i++) {
            int trip = i + 1;
            if (day == DayOfWeek.FRIDAY && trip >= 12 && trip <= 14) continue;
            int[] row = tripTimes[i];
            if (row == null || row.length != STOPS.size()) continue;
            int boarding = row[from];
            int arrival = row[to];
            if (boarding != 0 && boarding >= earliest && arrival > boarding) {
                return new Journey(trip, from, to, campusTime.toLocalDate(), row);
            }
        }
        return null;
    }

    private BuggySchedule() {}
}
