package com.example.buggygo.member3;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.buggygo.R;
import com.example.buggygo.database.BuggyDatabase;
import com.example.buggygo.database.BuggyTripDao;
import com.example.buggygo.database.CampusStops;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

public final class JourneyPlannerFragment extends StopScreen {

    public interface ReminderHost {
        void openReminder(BuggySchedule.Journey journey);
    }


    public interface WeatherHost {
        Boolean isRainingOnCampus();
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    Clock clock = Clock.systemUTC();
    private int searchVersion;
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
            from = CampusStops.canonicalName(state.getString("from", from));
            to = CampusStops.canonicalName(state.getString("to", to));
            String savedTime = state.getString("searchTime");
            if (savedTime != null) searchTime = LocalDateTime.parse(savedTime);
        }
        bindBack(view);
        view.findViewById(R.id.m3_view_map).setOnClickListener(v -> showJourneyOnMap());
        view.findViewById(R.id.m3_swap).setOnClickListener(v -> setStops(to, from));
        view.findViewById(R.id.m3_find).setOnClickListener(v -> findJourney(campusNow()));
        view.findViewById(R.id.m3_reminder).setOnClickListener(v -> {
            searchTime = campusNow();
            refresh(suggestion);
        });
        bindSelectors();
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    private LocalDateTime campusNow() {
        return LocalDateTime.ofInstant(clock.instant(), BuggySchedule.CAMPUS_ZONE);
    }

    void findJourney(LocalDateTime campusTime) {
        searchTime = campusTime;
        refresh();
    }

    private void showJourneyOnMap() {
        if (suggestion == null) return;
        Bundle stops = new Bundle();
        stops.putString(CampusMapFragment.BOARDING_STOP, suggestion.from);
        stops.putString(CampusMapFragment.DESTINATION_STOP, suggestion.to);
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


    public void refresh() {
        refresh(null);
    }

    private void refresh(BuggySchedule.Journey reminderJourney) {
        int version = ++searchVersion;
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
                showResult(root, R.string.m3_loading, rain);
                loadJourney(root, version, rain, reminderJourney);
                return;
            }
        }
        showResult(root, message, rain);
    }

    private void loadJourney(View root, int version, Boolean rain, BuggySchedule.Journey reminderJourney) {
        BuggyDatabase database = BuggyDatabase.getInstance(root.getContext());
        LocalDateTime time = searchTime;
        String boarding = from;
        String destination = to;
        database.getQueryExecutor().execute(() -> {
            try {
                database.ensureTimetable();
                BuggyTripDao dao = database.buggyTripDao();
                String day = time.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                int[][] times = BuggySchedule.toTripTimes(dao.getTripsForDay(day));
                BuggySchedule.Journey result = BuggySchedule.next(boarding, destination, time, times);
                root.post(() -> {
                    // Ignore results from an older search or a screen that has closed.
                    if (getView() != root || version != searchVersion) return;
                    suggestion = result;
                    showResult(root, result == null ? R.string.m3_none : 0, rain);
                    if (result != null && reminderJourney != null && isResumed()) {
                        ReminderHost target = host(ReminderHost.class);
                        if (result.trip != reminderJourney.trip || !result.date.equals(reminderJourney.date)
                                || !result.boarding.equals(reminderJourney.boarding)
                                || !result.arrival.equals(reminderJourney.arrival))
                            showResult(root, R.string.m3_change, rain);
                        else if (target != null) target.openReminder(result);
                    }
                });
            } catch (RuntimeException error) {
                Log.e("JourneyPlanner", "Could not read the shared timetable", error);
                root.post(() -> {
                    if (getView() == root && version == searchVersion)
                        showResult(root, R.string.m3_load_error, rain);
                });
            }
        });
    }

    private void showResult(View root, int message, Boolean rain) {
        TextView status = root.findViewById(R.id.m3_status);
        String notice = message == 0 ? "" : getString(message);
        if (message == 0 && rain == null && suggestion != null) notice = getString(R.string.m3_unknown);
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
