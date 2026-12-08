package com.example.buggygo.member3;

import com.example.buggygo.database.BuggyTrip;
import java.util.Arrays;
import org.junit.Test;
import java.time.LocalDateTime;
import java.time.LocalTime;
import static org.junit.Assert.*;

public class BuggyScheduleTest {
    @Test public void roomRowsMatchMapNamesAndKeepSkippedStopsEmpty() {
        int[][] times = BuggySchedule.toTripTimes(Arrays.asList(
                new BuggyTrip("Block N", "Monday", 1, 7, 36),
                new BuggyTrip("East Gate", "Monday", 1, 7, 30)));
        LocalDateTime morning = LocalDateTime.parse("2026-10-12T07:30");
        assertEquals(6, BuggySchedule.next("EAST GATE", "Block N", morning, times).durationMinutes());
        assertNull(BuggySchedule.next("EAST GATE", "Block L", morning, times));
    }

    private BuggySchedule.Journey find(String time, String from, String to) {
        // Only the timetable rows needed by these calculation tests.
        int[][] times = new int[21][];
        times[0] = new int[]{0, 0, 730, 732, 0, 736, 0};
        times[3] = new int[]{847, 849, 852, 854, 858, 902, 905};
        times[11] = new int[]{1316, 1318, 1320, 1323, 1326, 1330, 1333};
        times[14] = new int[]{1430, 1432, 1434, 1437, 1440, 1444, 1447};
        times[17] = new int[]{1530, 1532, 1534, 1537, 1540, 0, 0};
        times[18] = new int[]{1600, 1602, 1604, 1607, 1610, 1614, 1617};
        times[20] = new int[]{1700, 1702, 1704, 1707, 1710, 1715, 1718};
        return BuggySchedule.next(from, to, LocalDateTime.parse(time), times);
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
}
