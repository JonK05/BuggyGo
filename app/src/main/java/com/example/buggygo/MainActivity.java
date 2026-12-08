package com.example.buggygo;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    private CountDownTimer countDownTimer;

    // Sample buggy schedules (int[]{hour, minute}) per campus stop
    private final Map<String, List<int[]>> stopSchedules = new LinkedHashMap<>() {{
        put("Block A", Arrays.asList(
                new int[]{8, 30}, new int[]{10, 30}, new int[]{12, 30},
                new int[]{14, 30}, new int[]{16, 30}, new int[]{18, 0}
        ));
        put("Block D (Library)", Arrays.asList(
                new int[]{8, 40}, new int[]{10, 40}, new int[]{12, 40},
                new int[]{14, 40}, new int[]{16, 40}, new int[]{18, 10}
        ));
        put("Student Pavilion", Arrays.asList(
                new int[]{8, 50}, new int[]{10, 50}, new int[]{12, 50},
                new int[]{14, 50}, new int[]{16, 50}, new int[]{18, 20}
        ));
        put("Main Gate", Arrays.asList(
                new int[]{9, 0}, new int[]{11, 0}, new int[]{13, 0},
                new int[]{15, 0}, new int[]{17, 0}, new int[]{18, 30}
        ));
    }};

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

        setupGreeting();
        setupStopDropdown();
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

    private void setupStopDropdown() {
        List<String> stops = new ArrayList<>(stopSchedules.keySet());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                stops
        );
        dropdownStop.setAdapter(adapter);

        String defaultStop = stops.get(0);
        dropdownStop.setText(defaultStop, false);
        updateNextBuggyForStop(defaultStop);

        dropdownStop.setOnItemClickListener((parent, view, position, id) -> {
            String selectedStop = stops.get(position);
            updateNextBuggyForStop(selectedStop);
        });
    }

    private void updateNextBuggyForStop(String stopName) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        Calendar now = Calendar.getInstance();
        List<int[]> schedules = stopSchedules.get(stopName);
        if (schedules == null || schedules.isEmpty()) return;

        Calendar targetCal = null;
        for (int[] timePair : schedules) {
            Calendar candidate = Calendar.getInstance();
            candidate.set(Calendar.HOUR_OF_DAY, timePair[0]);
            candidate.set(Calendar.MINUTE, timePair[1]);
            candidate.set(Calendar.SECOND, 0);

            if (candidate.after(now)) {
                targetCal = candidate;
                break;
            }
        }

        if (targetCal == null) {
            int[] firstTime = schedules.get(0);
            targetCal = Calendar.getInstance();
            targetCal.add(Calendar.DAY_OF_YEAR, 1);
            targetCal.set(Calendar.HOUR_OF_DAY, firstTime[0]);
            targetCal.set(Calendar.MINUTE, firstTime[1]);
            targetCal.set(Calendar.SECOND, 0);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        tvNextArrivalTime.setText(sdf.format(targetCal.getTime()));

        long millisUntilArrival = targetCal.getTimeInMillis() - now.getTimeInMillis();
        startCountdown(millisUntilArrival);
    }

    private void startCountdown(long millisInFuture) {
        countDownTimer = new CountDownTimer(millisInFuture, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalMinutes = millisUntilFinished / 60000;
                long hours = totalMinutes / 60;
                long minutes = totalMinutes % 60;
                long seconds = (millisUntilFinished / 1000) % 60;

                if (hours > 0) {
                    tvCountdown.setText("Arriving in " + hours + "h " + minutes + "m");
                } else if (minutes > 0) {
                    tvCountdown.setText("Arriving in " + minutes + " minutes (" + seconds + "s)");
                } else {
                    tvCountdown.setText("Arriving in " + seconds + " seconds");
                }
            }

            @Override
            public void onFinish() {
                tvCountdown.setText("Buggy is arriving now!");
            }
        }.start();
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
                Toast.makeText(this, "Opening Journey Planner...", Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
