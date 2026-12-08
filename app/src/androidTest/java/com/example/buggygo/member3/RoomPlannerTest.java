package com.example.buggygo.member3;

import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import com.example.buggygo.R;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoomPlannerTest {
    @Test public void fridayRoomJourneyOpensMapAndSurvivesBack() {
        try (ActivityScenario<Member3PreviewActivity> screen =
                     ActivityScenario.launch(Member3PreviewActivity.class)) {
            screen.onActivity(activity -> {
                JourneyPlannerFragment planner = (JourneyPlannerFragment) activity
                        .getSupportFragmentManager().findFragmentById(R.id.preview_screen);
                planner.findJourney(LocalDateTime.parse("2026-12-04T12:30"));
            });
            awaitResult(screen);
            screen.onActivity(activity -> {
                assertEquals(activity.getString(R.string.m3_trip, 15),
                        ((TextView) activity.findViewById(R.id.m3_title)).getText().toString());
                assertEquals("2:30 PM", ((TextView) activity.findViewById(R.id.m3_boarding)).getText().toString());
                assertEquals("2:32 PM", ((TextView) activity.findViewById(R.id.m3_arrival)).getText().toString());
                assertEquals("2 minutes", ((TextView) activity.findViewById(R.id.m3_duration)).getText().toString());
                activity.findViewById(R.id.m3_view_map).performClick();
                activity.getSupportFragmentManager().executePendingTransactions();
                TextView label = activity.findViewById(R.id.m3_map_journey);
                assertTrue(label.getText().toString().startsWith("Block B → Block D"));
                activity.getSupportFragmentManager().popBackStackImmediate();
            });
            awaitResult(screen);
            screen.onActivity(activity -> {
                assertEquals(activity.getString(R.string.m3_trip, 15),
                        ((TextView) activity.findViewById(R.id.m3_title)).getText().toString());
            });
        }
    }

    private void awaitResult(ActivityScenario<Member3PreviewActivity> screen) {
        AtomicBoolean ready = new AtomicBoolean();
        long deadline = SystemClock.elapsedRealtime() + 10000;
        while (SystemClock.elapsedRealtime() < deadline) {
            screen.onActivity(activity -> ready.set(
                    activity.findViewById(R.id.m3_result).getVisibility() == View.VISIBLE));
            if (ready.get()) return;
            SystemClock.sleep(50);
        }
        fail("Timed out waiting for the Room journey");
    }
}
