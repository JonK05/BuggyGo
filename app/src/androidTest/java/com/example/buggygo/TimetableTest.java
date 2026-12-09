package com.example.buggygo;

import android.os.SystemClock;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import org.junit.Test;
import java.util.concurrent.atomic.AtomicBoolean;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withSpinnerText;
import static org.junit.Assert.*;

public class TimetableTest {
    @Test public void fridayAndWeekendUseOnlyPublishedStopRows() {
        try (ActivityScenario<TimetableActivity> screen = ActivityScenario.launch(TimetableActivity.class)) {
            screen.onActivity(activity -> {
                ((Spinner) activity.findViewById(R.id.timetableStop)).setSelection(2); // East Gate
                ((Spinner) activity.findViewById(R.id.timetableDay)).setSelection(4); // Friday
            });
            awaitRows(screen, false);
            screen.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.timetableRows);
                assertEquals(17, list.getCount()); // Trip 3 skips East Gate; 12–14 skip Friday.
                assertEquals("Trip 1 · 7:30 AM", list.getItemAtPosition(0));
                assertEquals("Trip 4 · 8:52 AM", list.getItemAtPosition(2));
                assertEquals("Trip 15 · 2:34 PM", list.getItemAtPosition(10));
                ((Spinner) activity.findViewById(R.id.timetableDay)).setSelection(5);
            });
            awaitRows(screen, true);
        }
    }

    private void awaitRows(ActivityScenario<TimetableActivity> screen, boolean empty) {
        long end = SystemClock.elapsedRealtime() + 10000;
        AtomicBoolean ready = new AtomicBoolean();
        while (SystemClock.elapsedRealtime() < end) {
            screen.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.timetableRows);
                TextView message = activity.findViewById(R.id.timetableStatus);
                ready.set(empty ? list.getCount() == 0 && message.getText().equals(activity.getString(R.string.tt_empty))
                        : list.getCount() == 17);
            });
            if (ready.get()) return;
            SystemClock.sleep(50);
        }
        fail("Timed out waiting for the timetable");
    }

    @Test public void homeAndMapOpenTimetableAndBackReturnsToCaller() {
        try (ActivityScenario<MainActivity> home = ActivityScenario.launch(MainActivity.class)) {
            home.onActivity(activity -> activity.findViewById(R.id.btnViewTimetable).performClick());
            onView(withId(R.id.timetableDay)).check(matches(isDisplayed()));
            pressBack();
            onView(withId(R.id.nav_timetable)).perform(click());
            onView(withId(R.id.btnBack)).perform(click());
            onView(withId(R.id.nav_map)).perform(click());
            onView(withId(R.id.m3_stop)).perform(click());
            onView(androidx.test.espresso.matcher.ViewMatchers.withText("Block N")).perform(click());
            onView(withId(R.id.m3_timetable)).perform(click());
            onView(withId(R.id.timetableStop)).check(matches(withSpinnerText("Block N")));
            pressBack();
            onView(withId(R.id.m3_stop)).check(matches(isDisplayed()));
        }
    }
}