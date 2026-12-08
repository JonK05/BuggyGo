package com.example.buggygo.member3;

import com.example.buggygo.database.BuggyTrip;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;


public final class BuggySchedule {
    public static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kuala_Lumpur");
    public static final List<String> STOPS = Collections.unmodifiableList(Arrays.asList(
            "Block B", "Block D", "EAST GATE", "Block F", "Block L", "Block N", "Sport Complex Car Park"));

    public static final class Journey {
        public final int trip;
        public final String from, to;
        public final LocalDate date;
        public final LocalTime boarding, arrival;
        public long durationMinutes() {
            return Duration.between(boarding, arrival).toMinutes();
        }

        private Journey(int trip, int from, int to, LocalDate date, int[] row) {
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

    static int[][] toTripTimes(List<BuggyTrip> records) {
        int lastTrip = 0;
        for (BuggyTrip record : records) lastTrip = Math.max(lastTrip, record.tripNumber);
        int[][] times = new int[lastTrip][STOPS.size()];
        for (BuggyTrip record : records) {
            if (record.tripNumber < 1) continue;
            for (int stop = 0; stop < STOPS.size(); stop++) {
                if (STOPS.get(stop).equalsIgnoreCase(record.stopName)) {
                    // Missing stops stay zero. Official trip numbers start at one.
                    times[record.tripNumber - 1][stop] = record.hour * 100 + record.minute;
                    break;
                }
            }
        }
        return times;
    }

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
