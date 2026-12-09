package com.example.buggygo;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.buggygo.database.BuggyDatabase;
import com.example.buggygo.member3.BuggySchedule;
import com.example.buggygo.member3.JourneyPlannerActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting;
    private AutoCompleteTextView dropdownStop;
    private TextView tvNextArrivalTime;
    private TextView tvCountdown;
    private TextView tvWeatherTitle;
    private TextView tvWeatherMessage;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);
    Clock clock = Clock.systemUTC();
    private FavouriteStopStore favourites;
    private HomeSchedule schedule;
    private LocalDateTime displayedArrival;
    private TextView tvArrivalDate;
    private TextView preferenceHint;
    private int loadVersion;
    private final Runnable tick = this::refreshArrival;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvGreeting = findViewById(R.id.tvGreeting);
        dropdownStop = findViewById(R.id.dropdownStop);
        tvNextArrivalTime = findViewById(R.id.tvNextArrivalTime);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvWeatherTitle = findViewById(R.id.tvWeatherTitle);
        tvWeatherMessage = findViewById(R.id.tvWeatherMessage);

        tvArrivalDate = findViewById(R.id.tvArrivalDate);
        preferenceHint = findViewById(R.id.preferenceHint);
        favourites = new FavouriteStopStore(this);
        findViewById(R.id.retryTimetable).setOnClickListener(v -> loadTimetable());
        setupQuickAccess();
        setupNavigation();
        fetchWeatherAdvisory();
    }

    private void setupNavigation() {
        // Android 15+ draws the status bar over the light Home header.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .setAppearanceLightStatusBars(true);
        }

        // The bell opens saved reminders without selecting a trip.
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, ReminderActivity.class)));

        BottomNavigationView navigation = findViewById(R.id.bottomNav);
        navigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_home) return true;
            if (item.getItemId() == R.id.nav_favourites) {
                startActivity(new Intent(this, FavouriteStopsActivity.class));
            } else if (item.getItemId() == R.id.nav_map) {
                startActivity(CampusMapActivity.forStop(this, dropdownStop.getText().toString()));
            } else {
                Toast.makeText(this, getString(R.string.member_unavailable, item.getTitle()),
                        Toast.LENGTH_SHORT).show();
            }
            // This activity still represents Home when the user comes back.
            return false;
        });
    }

    private void setupGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) {
            tvGreeting.setText(R.string.greeting_morning);
        } else if (hour < 18) {
            tvGreeting.setText(R.string.greeting_afternoon);
        } else {
            tvGreeting.setText(R.string.greeting_evening);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        setupGreeting();
        loadTimetable();
    }

    @Override
    protected void onPause() {
        ++loadVersion;
        tvCountdown.removeCallbacks(tick);
        super.onPause();
    }

    private void loadTimetable() {
        int version = ++loadVersion;
        tvCountdown.removeCallbacks(tick);
        dropdownStop.setEnabled(false);
        findViewById(R.id.retryTimetable).setVisibility(View.GONE);
        tvNextArrivalTime.setText(R.string.home_loading);
        tvArrivalDate.setText(null);
        tvCountdown.setText(null);
        try {
            BuggyDatabase db = BuggyDatabase.getInstance(this);
            db.getQueryExecutor().execute(() -> {
                try {
                    db.ensureTimetable();
                    HomeSchedule loaded = new HomeSchedule(db.buggyTripDao().getAllTrips());
                    runOnUiThread(() -> {
                        if (version == loadVersion) showTimetable(loaded);
                    });
                } catch (RuntimeException error) {
                    Log.w("Home", "Could not read timetable", error);
                    runOnUiThread(() -> {
                        if (version == loadVersion) showTimetableError();
                    });
                }
            });
        } catch (RuntimeException error) {
            Log.w("Home", "Could not open timetable", error);
            showTimetableError();
        }
    }

    private void showTimetableError() {
        dropdownStop.setText("", false);
        preferenceHint.setText(null);
        tvNextArrivalTime.setText(R.string.home_no_time);
        tvCountdown.setText(R.string.home_load_error);
        findViewById(R.id.retryTimetable).setVisibility(View.VISIBLE);
    }

    private void showTimetable(HomeSchedule loaded) {
        List<String> stops = loaded.stops();
        if (stops.isEmpty()) {
            showTimetableError();
            return;
        }
        schedule = loaded;
        displayedArrival = null;
        favourites.setAvailableStops(stops);
        String preferred = favourites.getPreferred();
        // Display a fallback without silently saving it when the user removed their preference.
        String selected = stops.contains(preferred) ? preferred : stops.get(0);
        preferenceHint.setText(preferred == null ? R.string.home_default_hint
                : selected.equals(preferred) ? R.string.home_preference_hint : R.string.home_unavailable_hint);
        dropdownStop.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, stops));
        dropdownStop.setText(selected, false);
        dropdownStop.setEnabled(true);
        dropdownStop.setOnItemClickListener((parent, view, position, id) -> {
            String stop = (String) parent.getItemAtPosition(position);
            favourites.chooseFromHome(stop);
            preferenceHint.setText(R.string.home_preference_hint);
            refreshArrival();
        });
        refreshArrival();
    }

    private void refreshArrival() {
        tvCountdown.removeCallbacks(tick);
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), BuggySchedule.CAMPUS_ZONE);
        LocalDateTime next = schedule.next(dropdownStop.getText().toString(), now);
        if (next == null) {
            displayedArrival = null;
            tvNextArrivalTime.setText(R.string.home_no_time);
            tvArrivalDate.setText(null);
            tvCountdown.setText(R.string.home_no_service);
            return;
        }
        if (!next.equals(displayedArrival)) {
            displayedArrival = next;
            tvNextArrivalTime.setText(TIME.format(next));
            tvArrivalDate.setText(getString(R.string.home_service_date, DATE.format(next)));
        }
        long seconds = (Duration.between(now, next).toMillis() + 999) / 1000;
        if (seconds >= 3600) {
            tvCountdown.setText(getString(R.string.home_hours, seconds / 3600, seconds / 60 % 60));
        } else {
            tvCountdown.setText(getString(R.string.home_minutes, seconds / 60, seconds % 60));
        }
        // Recheck the in-memory schedule at the next second, including when a trip rolls over.
        tvCountdown.postDelayed(tick, 1000 - now.getNano() / 1_000_000);
    }

    private void fetchWeatherAdvisory() {
        // Coordinates set to Kampar, Perak; update if your campus uses different coordinates
        Call<OpenMeteoService.WeatherResponse> call = OpenMeteoService.getApi().getForecast(
                4.3389,
                101.1432,
                "precipitation,weather_code",
                "precipitation_probability_max",
                "auto"
        );

        call.enqueue(new Callback<OpenMeteoService.WeatherResponse>() {
            @Override
            public void onResponse(
                    Call<OpenMeteoService.WeatherResponse> call,
                    Response<OpenMeteoService.WeatherResponse> response
            ) {
                if (!response.isSuccessful() || response.body() == null) {
                    showFallbackWeather();
                    return;
                }

                OpenMeteoService.WeatherResponse body = response.body();
                double currentPrecip = (body.current != null) ? body.current.precipitation : 0.0;
                int weatherCode = (body.current != null) ? body.current.weather_code : 0;
                int maxRainProb = (body.daily != null
                        && body.daily.precipitation_probability_max != null
                        && !body.daily.precipitation_probability_max.isEmpty())
                        ? body.daily.precipitation_probability_max.get(0)
                        : 0;

                boolean isRainExpected = currentPrecip > 0.0 || weatherCode >= 51 || maxRainProb >= 50;

                if (isRainExpected) {
                    tvWeatherTitle.setText("Weather Advisory");
                    tvWeatherMessage.setText("Rain expected today (" + maxRainProb + "% chance). Check official service updates.");
                } else {
                    tvWeatherTitle.setText("Clear Campus Weather");
                    tvWeatherMessage.setText("Normal buggy operations expected today (" + maxRainProb + "% rain chance).");
                }
            }

            @Override
            public void onFailure(Call<OpenMeteoService.WeatherResponse> call, Throwable t) {
                showFallbackWeather();
            }
        });
    }

    private void showFallbackWeather() {
        tvWeatherTitle.setText("Weather Advisory");
        tvWeatherMessage.setText("Unable to load live weather. Check official service updates.");
    }

    private void setupQuickAccess() {
        MaterialCardView btnTimetable = findViewById(R.id.btnViewTimetable);
        MaterialCardView btnJourney = findViewById(R.id.btnPlanJourney);

        btnTimetable.setOnClickListener(v ->
                Toast.makeText(this, "Opening Full Timetable...", Toast.LENGTH_SHORT).show()
        );
        btnJourney.setOnClickListener(v ->
                startActivity(new Intent(this, JourneyPlannerActivity.class))
        );
    }
}
