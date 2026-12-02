package com.example.buggygo.member3;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.example.buggygo.R;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class JourneyPlannerFragment extends StopScreen {
    /** Implement on a parent Fragment or Activity when the reminder feature is ready. */
    public interface ReminderHost {
        void openReminder(BuggySchedule.Journey journey);
    }

    /** Optional shared weather integration. Null means current conditions are unknown. */
    public interface WeatherHost {
        Boolean isRainingOnCampus();
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private String from = BuggySchedule.STOPS.get(0);
    private String to = BuggySchedule.STOPS.get(1);
    // Use the original search time when Android restores the planner after viewing the map.
    private LocalDateTime searchTime;
    private BuggySchedule.Journey suggestion;

    public JourneyPlannerFragment() {
        super(R.layout.fragment_m3_planner);
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        if (state != null) {
            from = state.getString("from", from);
            to = state.getString("to", to);
            String savedTime = state.getString("searchTime");
            if (savedTime != null) searchTime = LocalDateTime.parse(savedTime);
        }
        bindBack(view);
        view.findViewById(R.id.m3_view_map).setOnClickListener(v -> showJourneyOnMap());
        view.findViewById(R.id.m3_swap).setOnClickListener(v -> setStops(to, from));
        view.findViewById(R.id.m3_find).setOnClickListener(v -> {
            searchTime = LocalDateTime.now(BuggySchedule.CAMPUS_ZONE);
            refresh();
        });
        view.findViewById(R.id.m3_reminder).setOnClickListener(v -> {
            BuggySchedule.Journey previous = suggestion;
            searchTime = LocalDateTime.now(BuggySchedule.CAMPUS_ZONE);
            refresh();
            ReminderHost target = host(ReminderHost.class);
            if (previous == null || suggestion == null || target == null) return;
            if (previous.trip == suggestion.trip && previous.date.equals(suggestion.date)) {
                target.openReminder(suggestion);
            } else {
                TextView status = view.findViewById(R.id.m3_status);
                status.setText(R.string.m3_change);
                status.setVisibility(View.VISIBLE);
            }
        });
        bindSelectors();
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    private void showJourneyOnMap() {
        if (suggestion == null) return;
        Bundle stops = new Bundle();
        stops.putString(CampusMapFragment.BOARDING_STOP, suggestion.from);
        stops.putString(CampusMapFragment.DESTINATION_STOP, suggestion.to);
        stops.putLongArray(CampusMapFragment.TRIP_TIMES, suggestion.scheduledMillis());
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(getId(), CampusMapFragment.class, stops)
                .addToBackStack(null)
                .commit();
    }

    private void setStops(String origin, String destination) {
        from = origin;
        to = destination;
        searchTime = null;
        bindSelectors();
        refresh();
    }

    private void bindSelectors() {
        View root = requireView();
        selectStop(root.findViewById(R.id.m3_from), R.string.m3_from, from, stop -> setStops(stop, to));
        selectStop(root.findViewById(R.id.m3_to), R.string.m3_to, to, stop -> setStops(from, stop));
    }

    /** The weather owner may call this when its advisory changes. */
    public void refresh() {
        View root = getView();
        if (root == null) return;
        WeatherHost weather = host(WeatherHost.class);
        Boolean rain = weather == null ? null : weather.isRainingOnCampus();
        suggestion = null;
        int message = R.string.m3_choose;
        if (Boolean.TRUE.equals(rain)) message = R.string.m3_rain;
        else if (searchTime != null) {
            if (from.equals(to)) message = R.string.m3_same;
            else if (!BuggySchedule.covers(searchTime.toLocalDate())) message = R.string.m3_outside;
            else if (searchTime.getDayOfWeek().getValue() > 5) message = R.string.m3_weekend;
            else {
                suggestion = BuggySchedule.next(from, to, searchTime);
                message = suggestion == null ? R.string.m3_none : 0;
            }
        }
        TextView status = root.findViewById(R.id.m3_status);
        String notice = message == 0 ? "" : getString(message);
        if (rain == null && suggestion != null) notice = getString(R.string.m3_unknown);
        status.setText(notice);
        status.setVisibility(notice.isEmpty() ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.m3_result).setVisibility(suggestion == null ? View.GONE : View.VISIBLE);
        enableAction(root.findViewById(R.id.m3_reminder), suggestion != null && host(ReminderHost.class) != null);
        if (suggestion != null) {
            ((TextView) root.findViewById(R.id.m3_title)).setText(getString(R.string.m3_trip, suggestion.trip));
            ((TextView) root.findViewById(R.id.m3_boarding)).setText(TIME.format(suggestion.boarding));
            ((TextView) root.findViewById(R.id.m3_arrival)).setText(TIME.format(suggestion.arrival));
            ((TextView) root.findViewById(R.id.m3_duration)).setText(getString(R.string.m3_minutes,
                    suggestion.durationMinutes()));
        }
    }

    @Override public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("from", from);
        state.putString("to", to);
        if (searchTime != null) state.putString("searchTime", searchTime.toString());
    }
}
