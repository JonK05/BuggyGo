package com.example.buggygo;

import android.Manifest;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;

import android.content.Intent;
import android.content.pm.PackageManager;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import android.net.Uri;

import android.os.Build;
import android.os.Bundle;

import android.provider.Settings;

import android.view.View;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ReminderActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFICATIONS = 40;

    private TextView tvSelectedTrip;
    private TextView tvDate;
    private TextView tvTime;
    private TextView tvEmpty;

    private LinearLayout reminderContainer;

    private RadioGroup radioMinutes;

    private final Calendar selected =
            Calendar.getInstance();

    private String stopName = "Block B";

    private int tripNumber = 8;


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_reminder);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }


        // Connect XML Components

        tvSelectedTrip =
                findViewById(R.id.tvSelectedTrip);

        tvDate =
                findViewById(R.id.tvDate);

        tvTime =
                findViewById(R.id.tvTime);

        tvEmpty =
                findViewById(R.id.tvEmpty);

        radioMinutes =
                findViewById(R.id.radioMinutes);

        reminderContainer =
                findViewById(R.id.reminderContainer);


        // Demo Data
        // Future integration:
        // Member 3 passes stop_name, trip_number,
        // scheduled_time_millis.

        if (getIntent().hasExtra("stop_name")) {

            stopName =
                    getIntent().getStringExtra("stop_name");
        }

        if (stopName == null
                || stopName.trim().isEmpty()) {

            stopName = "Block B";
        }

        tripNumber =
                getIntent().getIntExtra(
                        "trip_number",
                        8
                );


        if (getIntent().hasExtra(
                "scheduled_time_millis")) {

            selected.setTimeInMillis(
                    getIntent().getLongExtra(
                            "scheduled_time_millis",
                            System.currentTimeMillis()
                                    + 20 * 60_000L
                    )
            );

        } else {

            // Demo arrival in 20 minutes

            selected.add(
                    Calendar.MINUTE,
                    20
            );
        }


        selected.set(Calendar.SECOND, 0);

        selected.set(Calendar.MILLISECOND, 0);


        // Display Selected Trip

        tvSelectedTrip.setText(
                "Trip " + tripNumber
                        + "  •  " + stopName
                        + (getIntent().hasExtra("stop_name")
                        ? ""
                        : "  (DEMO DATA)")
        );


        updateDateTimeLabels();


        // Button Events

        findViewById(R.id.btnDate)
                .setOnClickListener(v -> pickDate());

        findViewById(R.id.btnTime)
                .setOnClickListener(v -> pickTime());

        findViewById(R.id.btnSetReminder)
                .setOnClickListener(v -> saveReminder());

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());


        // Display Saved Reminders

        renderReminders();
    }


    @Override
    protected void onResume() {

        super.onResume();

        if (reminderContainer != null) {

            renderReminders();
        }
    }


    // Select Date

    private void pickDate() {

        DatePickerDialog picker =
                new DatePickerDialog(
                        this,
                        (view, year, month, day) -> {

                            selected.set(
                                    Calendar.YEAR,
                                    year
                            );

                            selected.set(
                                    Calendar.MONTH,
                                    month
                            );

                            selected.set(
                                    Calendar.DAY_OF_MONTH,
                                    day
                            );

                            updateDateTimeLabels();

                        },
                        selected.get(Calendar.YEAR),
                        selected.get(Calendar.MONTH),
                        selected.get(Calendar.DAY_OF_MONTH)
                );


        picker.getDatePicker().setMinDate(
                System.currentTimeMillis()
                        - 86_400_000L
        );

        picker.show();
    }


    // Select Time

    private void pickTime() {

        new TimePickerDialog(
                this,
                (view, hour, minute) -> {

                    selected.set(
                            Calendar.HOUR_OF_DAY,
                            hour
                    );

                    selected.set(
                            Calendar.MINUTE,
                            minute
                    );

                    selected.set(
                            Calendar.SECOND,
                            0
                    );

                    selected.set(
                            Calendar.MILLISECOND,
                            0
                    );

                    updateDateTimeLabels();

                },
                selected.get(Calendar.HOUR_OF_DAY),
                selected.get(Calendar.MINUTE),
                false
        ).show();
    }


    // Update Date and Time Labels

    private void updateDateTimeLabels() {

        Date date = selected.getTime();

        tvDate.setText(
                new SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.getDefault()
                ).format(date)
        );

        tvTime.setText(
                new SimpleDateFormat(
                        "h:mm a",
                        Locale.getDefault()
                ).format(date)
        );
    }


    // Check Android Permissions

    private boolean ensurePermissions() {

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.TIRAMISU) {

            if (checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        REQUEST_NOTIFICATIONS
                );

                Toast.makeText(
                        this,
                        "Allow notifications, then tap Set Reminder again",
                        Toast.LENGTH_LONG
                ).show();

                return false;
            }
        }


        if (!ReminderSchedular.canUseExactAlarm(this)) {

            new AlertDialog.Builder(this)

                    .setTitle("Allow precise reminders")

                    .setMessage(
                            "Android requires special alarm access "
                                    + "to send the reminder at the "
                                    + "selected time. Enable Alarms "
                                    + "& reminders in Settings, then "
                                    + "return and tap Set Reminder again."
                    )

                    .setPositiveButton(
                            "Open Settings",
                            (dialog, which) -> {

                                try {

                                    Intent intent = new Intent(
                                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                                    );

                                    intent.setData(
                                            Uri.parse(
                                                    "package:"
                                                            + getPackageName()
                                            )
                                    );

                                    startActivity(intent);

                                } catch (Exception e) {

                                    Toast.makeText(
                                            this,
                                            "Open Settings > Apps > "
                                                    + "Special app access > "
                                                    + "Alarms & reminders",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            }
                    )

                    .setNegativeButton(
                            "Cancel",
                            null
                    )

                    .show();

            return false;
        }

        return true;
    }


    // Save Reminder

    private void saveReminder() {

        int minutesBefore =
                radioMinutes.getCheckedRadioButtonId()
                        == R.id.rb10 ? 10 : 5;


        long notificationAt =
                selected.getTimeInMillis()
                        - minutesBefore * 60_000L;


        // Validate Reminder Time

        if (notificationAt
                <= System.currentTimeMillis() + 5_000L) {

            Toast.makeText(
                    this,
                    "Choose a trip time more than "
                            + minutesBefore
                            + " minutes from now",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }


        if (!ensurePermissions()) {

            return;
        }


        // Create Reminder Object

        ReminderItem reminder =
                new ReminderItem();

        reminder.id =
                ReminderStore.nextId(this);

        reminder.stopName =
                stopName;

        reminder.tripNumber =
                tripNumber;

        reminder.scheduledAtMillis =
                selected.getTimeInMillis();

        reminder.minutesBefore =
                minutesBefore;

        reminder.enabled =
                true;

        reminder.delivered =
                false;


        // Save Reminder

        ReminderStore.upsert(
                this,
                reminder
        );


        // Schedule Notification

        if (!ReminderSchedular.schedule(
                this,
                reminder
        )) {

            ReminderStore.delete(
                    this,
                    reminder.id
            );

            Toast.makeText(
                    this,
                    "Could not schedule. Check alarm access and try again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }


        Toast.makeText(
                this,
                "Reminder saved",
                Toast.LENGTH_SHORT
        ).show();


        renderReminders();
    }


    // Display My Reminders

    private void renderReminders() {

        reminderContainer.removeAllViews();

        List<ReminderItem> all =
                ReminderStore.getAll(this);


        tvEmpty.setVisibility(
                all.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );


        for (ReminderItem reminder : all) {

            LinearLayout row =
                    new LinearLayout(this);

            row.setOrientation(
                    LinearLayout.VERTICAL
            );

            row.setPadding(
                    dp(14),
                    dp(12),
                    dp(14),
                    dp(12)
            );


            // Card Background

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(
                    0xFFFFFFFF
            );

            background.setCornerRadius(
                    dp(12)
            );

            background.setStroke(
                    dp(1),
                    0xFFD7E0E8
            );

            row.setBackground(background);


            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            rowParams.bottomMargin =
                    dp(10);

            reminderContainer.addView(
                    row,
                    rowParams
            );


            // Reminder Information

            String scheduledAt =
                    new SimpleDateFormat(
                            "dd MMM yyyy, h:mm a",
                            Locale.getDefault()
                    ).format(
                            new Date(
                                    reminder.scheduledAtMillis
                            )
                    );


            TextView text =
                    new TextView(this);

            text.setText(
                    "Trip " + reminder.tripNumber
                            + "  •  " + reminder.stopName
                            + "\nScheduled: " + scheduledAt
                            + "\nReminder: "
                            + reminder.minutesBefore
                            + " minutes before"
                            + "\nStatus: " + statusOf(reminder)
            );

            text.setTextColor(
                    0xFF173C38
            );

            text.setTextSize(14);

            text.setTypeface(
                    null,
                    Typeface.NORMAL
            );

            row.addView(text);


            // Actions Layout

            LinearLayout actions =
                    new LinearLayout(this);

            actions.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            actions.setGravity(
                    android.view.Gravity.END
                            | android.view.Gravity.CENTER_VERTICAL
            );

            row.addView(actions);


            // Enable / Disable Switch

            Switch toggle =
                    new Switch(this);

            toggle.setText("Enabled");

            toggle.setTextSize(13);

            toggle.setChecked(
                    reminder.enabled
                            && reminder.notificationAtMillis()
                            > System.currentTimeMillis()
            );

            toggle.setEnabled(
                    reminder.notificationAtMillis()
                            > System.currentTimeMillis()
            );

            actions.addView(toggle);


            // Delete Button

            Button delete =
                    new Button(this);

            delete.setText("Remove");

            delete.setAllCaps(false);

            actions.addView(delete);


            // Switch Listener

            toggle.setOnCheckedChangeListener(
                    (button, isChecked) -> {

                        if (isChecked) {

                            if (!ensurePermissions()) {

                                renderReminders();

                                return;
                            }


                            reminder.enabled = true;

                            reminder.delivered = false;


                            ReminderStore.upsert(
                                    this,
                                    reminder
                            );


                            if (!ReminderSchedular.schedule(
                                    this,
                                    reminder
                            )) {

                                reminder.enabled = false;

                                ReminderStore.upsert(
                                        this,
                                        reminder
                                );

                                Toast.makeText(
                                        this,
                                        "Unable to enable reminder",
                                        Toast.LENGTH_LONG
                                ).show();
                            }

                        } else {

                            ReminderSchedular.cancel(
                                    this,
                                    reminder.id
                            );

                            reminder.enabled = false;

                            ReminderStore.upsert(
                                    this,
                                    reminder
                            );
                        }


                        renderReminders();
                    }
            );


            // Delete Listener

            delete.setOnClickListener(v -> {

                ReminderSchedular.cancel(
                        this,
                        reminder.id
                );

                ReminderStore.delete(
                        this,
                        reminder.id
                );

                renderReminders();
            });
        }
    }


    // Get Reminder Status

    private String statusOf(
            ReminderItem reminder) {

        if (reminder.delivered) {

            return "Delivered";
        }

        if (reminder.notificationAtMillis()
                <= System.currentTimeMillis()) {

            return "Expired";
        }

        return reminder.enabled
                ? "ON"
                : "OFF";
    }


    // Convert dp to pixels

    private int dp(int value) {

        return (int) (
                getResources()
                        .getDisplayMetrics()
                        .density * value
                        + 0.5f
        );
    }
}