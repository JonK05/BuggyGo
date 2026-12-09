package com.example.buggygo;

import com.example.buggygo.database.BuggyTrip;
import com.example.buggygo.database.CampusStops;
import com.example.buggygo.member3.BuggySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeMap;
import java.util.TreeSet;

/** One snapshot of the weekly Room timetable, indexed for the Home countdown. */
final class HomeSchedule {
    private final Map<String, Map<DayOfWeek, NavigableSet<LocalTime>>> times =
            new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final List<String> stops;

    HomeSchedule(List<BuggyTrip> rows) {
        for (BuggyTrip trip : rows) {
            String stop = CampusStops.canonicalName(trip.stopName);
            if (stop == null || stop.isEmpty() || trip.operatingDay == null
                    || trip.hour < 0 || trip.hour > 23 || trip.minute < 0 || trip.minute > 59) continue;
            DayOfWeek day;
            try {
                day = DayOfWeek.valueOf(trip.operatingDay.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException invalidDay) {
                continue;
            }
            if (!BuggySchedule.operates(day, trip.tripNumber)) continue;
            times.computeIfAbsent(stop, key -> new EnumMap<>(DayOfWeek.class))
                    .computeIfAbsent(day, key -> new TreeSet<>())
                    .add(LocalTime.of(trip.hour, trip.minute));
        }

        List<String> ordered = new ArrayList<>(CampusStops.ROUTE_ORDER);
        ordered.retainAll(times.keySet());
        for (String stop : times.keySet()) {
            if (!CampusStops.ROUTE_ORDER.contains(stop)) ordered.add(stop);
        }
        stops = Collections.unmodifiableList(ordered);
    }

    List<String> stops() {
        return stops;
    }

    LocalDateTime next(String stop, LocalDateTime campusNow) {
        if (stop == null) return null;
        Map<DayOfWeek, NavigableSet<LocalTime>> week = times.get(CampusStops.canonicalName(stop));
        if (week == null) return null;
        LocalDate today = campusNow.toLocalDate();
        LocalDate start = today.isBefore(BuggySchedule.FIRST_DAY) ? BuggySchedule.FIRST_DAY : today;
        // Include the same weekday next week in case today's last buggy has passed.
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate date = start.plusDays(offset);
            if (!BuggySchedule.covers(date)) break;
            NavigableSet<LocalTime> arrivals = week.get(date.getDayOfWeek());
            if (arrivals == null) continue;
            LocalTime next = date.equals(today) ? arrivals.higher(campusNow.toLocalTime()) : arrivals.first();
            if (next != null) return date.atTime(next);
        }
        return null;
    }
}
