package com.example.buggygo.member3;

import org.junit.Test;
import java.time.LocalDateTime;
import java.time.LocalTime;
import static org.junit.Assert.*;

public class BuggyScheduleTest {
    private BuggySchedule.Journey find(String time, String from, String to) {
        return BuggySchedule.next(from, to, LocalDateTime.parse(time));
    }

    @Test public void skipsStopsWithoutBothPublishedTimes() {
        assertEquals(1, find("2026-10-12T07:30", "EAST GATE", "Block N").trip);
        assertEquals(4, find("2026-10-12T07:31", "EAST GATE", "Block N").trip);
        assertEquals(18, find("2026-10-12T15:30", "Block B", "Block L").trip);
        assertEquals(19, find("2026-10-12T15:30", "Block B", "Block N").trip);
    }

    @Test public void excludesFridayMiddayTripsOnlyOnFriday() {
        assertEquals(12, find("2026-10-15T12:30", "Block B", "Block D").trip);
        assertEquals(15, find("2026-10-16T12:30", "Block B", "Block D").trip);
    }

    @Test public void respectsValidityDaysAndTravelDirection() {
        assertNull(find("2026-10-12T07:00", "Block A", "Block D"));
        assertNull(find("2026-10-09T07:00", "Block B", "Block D"));
        assertNull(find("2026-10-17T07:00", "Block B", "Block D"));
        assertNull(find("2027-01-01T07:00", "Block B", "Block D"));
        assertNull(find("2026-10-12T07:00", "Block D", "Block B"));
        assertNull(find("2026-10-12T07:00", "Block D", "Block D"));
        BuggySchedule.Journey last = find("2026-12-31T17:00", "Block B", "Sport Complex Car Park");
        assertEquals(21, last.trip);
        assertEquals(LocalTime.of(17, 18), last.arrival);
        assertNull(find("2026-12-31T17:01", "Block B", "Sport Complex Car Park"));
    }

    @Test public void suppliedTripKeepsItsNumberAndDurationAcrossTheHour() {
        int[][] tripTimes = new int[3][];
        tripTimes[2] = new int[]{745, 747, 0, 800, 803, 807, 810}; // Official Trip 3
        LocalDateTime morning = LocalDateTime.parse("2026-10-12T07:00");
        BuggySchedule.Journey journey = BuggySchedule.next("Block D", "Block F", morning, tripTimes);
        assertEquals(3, journey.trip);
        assertEquals(LocalTime.of(7, 47), journey.boarding);
        assertEquals(LocalTime.of(8, 0), journey.arrival);
        assertEquals(13, journey.durationMinutes());
        assertNull(BuggySchedule.next("EAST GATE", "Block F", morning, tripTimes));
    }

    @Test public void estimateRetainsEarlierServedStopsAndUsesMalaysiaServiceDate() {
        BuggySchedule.Journey journey = find("2026-12-01T07:50", "Block F", "Block N");
        long[] times = journey.scheduledMillis();
        assertEquals(3, journey.trip);
        assertEquals(java.time.Instant.parse("2026-11-30T23:47:00Z").toEpochMilli(), times[1]);
        assertEquals(0, times[2]); // Trip 3 skips East Gate between Block D and Block F.
        assertEquals(java.time.Instant.parse("2026-12-01T00:00:00Z").toEpochMilli(), times[3]);
    }
}
