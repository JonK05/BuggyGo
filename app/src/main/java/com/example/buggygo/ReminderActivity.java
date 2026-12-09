package com.example.buggygo;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.List;

public class ReminderActivity extends AppCompatActivity {
    private static final String STOP = "stop_name";
    private static final String TRIP = "trip_number";
    private static final String ARRIVAL = "scheduled_time_millis";
    static final String EXTRA_DEMO = "demo_trip";
    static final String EXTRA_CAMPUS_TIME = "campus_time";
    static final String EXTRA_MINUTES = "minutes_before";
    private static final int NONE = -1;
    private static final int NEW = 0;

    private final Calendar selected = Calendar.getInstance();
    private String stop;
    private int trip;
    private boolean demo;
    private boolean campusTime;
    private RadioGroup minutes;
    private LinearLayout rows;
    private int pending = NONE;
    private boolean requestedAlarmSettings;
    private final Runnable refresh = this::render;
    private final SharedPreferences.OnSharedPreferenceChangeListener changes = (prefs, key) -> {
        if (ReminderStore.ITEMS.equals(key)) rows.post(refresh);
    };

    private final ActivityResultLauncher<String> requestNotifications = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) continueEnable();
                else offerSettings(false);
            });

    private final ActivityResultLauncher<Intent> openSettings = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (pending == NONE) return;
                if (ReminderReceiver.notificationsAllowed(this) && ReminderScheduler.canUseExactAlarm(this)) {
                    continueEnable();
                } else if (ReminderReceiver.notificationsAllowed(this) && !requestedAlarmSettings) {
                    offerSettings(true);
                } else {
                    pending = NONE;
                    message(R.string.reminder_access_needed);
                }
            });
    public static Intent forTrip(Context context, String stop, int trip, long arrival) {
        return new Intent(context, ReminderActivity.class)
                .putExtra(EXTRA_CAMPUS_TIME, true)
                .putExtra(STOP, stop).putExtra(TRIP, trip).putExtra(ARRIVAL, arrival);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_reminder);
        rows = findViewById(R.id.reminderContainer);
        minutes = findViewById(R.id.radioMinutes);
        Intent intent = getIntent();
        stop = intent.getStringExtra(STOP);
        MemberNavigation.bind(this, View.NO_ID, stop);
        trip = intent.getIntExtra(TRIP, 0);
        long arrival = intent.getLongExtra(ARRIVAL, 0);
        boolean hasTrip = stop != null && !stop.trim().isEmpty() && trip > 0 && arrival > 0;
        demo = intent.getBooleanExtra(EXTRA_DEMO, false);
        campusTime = !demo && intent.getBooleanExtra(EXTRA_CAMPUS_TIME, false);
        if (state != null) {
            arrival = state.getLong(ARRIVAL, arrival);
            pending = state.getInt("pending", NONE);
            requestedAlarmSettings = state.getBoolean("alarmSettings");
        }
        selected.setTimeInMillis(arrival);
        int offset = state == null ? intent.getIntExtra(EXTRA_MINUTES, 5) : state.getInt(EXTRA_MINUTES, 5);
        minutes.check(offset == 10 ? R.id.rb10 : R.id.rb5);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.reminderForm).setVisibility(hasTrip ? View.VISIBLE : View.GONE);
        findViewById(R.id.noTrip).setVisibility(hasTrip ? View.GONE : View.VISIBLE);
        View editDemo = findViewById(R.id.editDemo);
        editDemo.setVisibility(demo && BuildConfig.DEBUG ? View.VISIBLE : View.GONE);
        View controls = findViewById(R.id.demoControls);
        controls.setVisibility(state != null && state.getBoolean("editingDemo") && demo
                && BuildConfig.DEBUG ? View.VISIBLE : View.GONE);
        editDemo.setOnClickListener(v -> controls.setVisibility(
                controls.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        findViewById(R.id.btnDate).setOnClickListener(v -> pickDate());
        findViewById(R.id.btnTime).setOnClickListener(v -> pickTime());
        findViewById(R.id.btnSetReminder).setOnClickListener(v -> beginEnable(NEW));
        if (hasTrip) showTrip();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putLong(ARRIVAL, selected.getTimeInMillis());
        state.putInt(EXTRA_MINUTES, offset());
        state.putInt("pending", pending);
        state.putBoolean("alarmSettings", requestedAlarmSettings);
        state.putBoolean("editingDemo", findViewById(R.id.demoControls).getVisibility() == View.VISIBLE);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ReminderStore.preferences(this).registerOnSharedPreferenceChangeListener(changes);
        ReminderScheduler.rescheduleFuture(this);
        render();
    }

    @Override
    protected void onPause() {
        ReminderStore.preferences(this).unregisterOnSharedPreferenceChangeListener(changes);
        rows.removeCallbacks(refresh);
        super.onPause();
    }

    private int offset() {
        return minutes.getCheckedRadioButtonId() == R.id.rb10 ? 10 : 5;
    }

    private void showTrip() {
        long arrival = selected.getTimeInMillis();
        ((TextView) findViewById(R.id.tvSelectedTrip)).setText(stop);
        ((TextView) findViewById(R.id.tvTime)).setText(ReminderTimes.time(this, arrival, campusTime));
        ((TextView) findViewById(R.id.tvDate)).setText(getString(
                demo ? R.string.reminder_demo_trip : R.string.reminder_trip, trip,
                ReminderTimes.date(this, arrival, campusTime)));
    }

    private void pickDate() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            selected.set(year, month, day);
            showTrip();
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void pickTime() {
        new TimePickerDialog(this, (view, hour, minute) -> {
            selected.set(Calendar.HOUR_OF_DAY, hour);
            selected.set(Calendar.MINUTE, minute);
            showTrip();
        }, selected.get(Calendar.HOUR_OF_DAY), selected.get(Calendar.MINUTE),
                DateFormat.is24HourFormat(this)).show();
    }

    private ReminderItem draft() {
        ReminderItem item = new ReminderItem();
        item.stopName = stop;
        item.tripNumber = trip;
        item.scheduledAtMillis = selected.getTimeInMillis();
        item.minutesBefore = offset();
        item.demo = demo;
        item.campusTime = campusTime;
        return item;
    }

    private void beginEnable(int id) {
        pending = id;
        requestedAlarmSettings = false;
        continueEnable();
    }

    private void continueEnable() {
        if (pending == NONE) return;
        // Read again after permission dialogs. An alarm may have fired while we were away.
        ReminderItem item = pending == NEW ? draft() : ReminderStore.find(this, pending);
        if (item == null || !item.canEnable(System.currentTimeMillis())) {
            pending = NONE;
            message(R.string.reminder_too_late);
        } else if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else if (!ReminderReceiver.notificationsAllowed(this)) {
            offerSettings(false);
        } else if (!ReminderScheduler.canUseExactAlarm(this)) {
            offerSettings(true);
        } else {
            pending = NONE;
            message(ReminderScheduler.enable(this, item) ? R.string.reminder_saved : R.string.reminder_failed);
        }
        render();
    }

    private void offerSettings(boolean alarm) {
        new AlertDialog.Builder(this)
                .setTitle(alarm ? R.string.reminder_allow_alarm : R.string.reminder_allow_notifications)
                .setMessage(alarm ? R.string.reminder_alarm_help : R.string.reminder_notification_help)
                .setPositiveButton(R.string.reminder_settings, (dialog, which) -> {
                    requestedAlarmSettings = alarm;
                    try {
                        openSettings.launch(settingsIntent(alarm));
                    } catch (ActivityNotFoundException e) {
                        pending = NONE;
                        message(R.string.reminder_access_needed);
                    }
                })
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> pending = NONE)
                .setOnCancelListener(dialog -> pending = NONE)
                .show();
    }

    private Intent settingsIntent(boolean alarm) {
        if (alarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName()));
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        NotificationChannel channel = manager == null ? null : manager.getNotificationChannel(ReminderReceiver.CHANNEL_ID);
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        if (channel != null && manager.areNotificationsEnabled()
                && channel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            intent.setAction(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, ReminderReceiver.CHANNEL_ID);
        }
        return intent;
    }

    private void render() {
        rows.removeCallbacks(refresh);
        rows.removeAllViews();
        List<ReminderItem> items = ReminderStore.getAll(this);
        findViewById(R.id.tvEmpty).setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        boolean exact = ReminderScheduler.canUseExactAlarm(this);
        boolean notifications = ReminderReceiver.notificationsAllowed(this);
        long now = System.currentTimeMillis();
        long next = Long.MAX_VALUE;
        for (ReminderItem item : items) {
            ReminderItem.Status status = item.status(now, exact, notifications);
            View row = getLayoutInflater().inflate(R.layout.item_reminder, rows, false);
            row.setTag(item.id);
            String title = getString(R.string.reminder_row_title, item.stopName,
                    ReminderTimes.time(this, item.scheduledAtMillis, item.campusTime));
            String details = getResources().getQuantityString(R.plurals.reminder_row_details,
                    item.minutesBefore, item.minutesBefore,
                    ReminderTimes.date(this, item.scheduledAtMillis, item.campusTime));
            if (item.demo) details = getString(R.string.reminder_demo_details, details);
            ((TextView) row.findViewById(R.id.reminderTitle)).setText(title);
            ((TextView) row.findViewById(R.id.reminderDetails)).setText(details);
            TextView statusView = row.findViewById(R.id.reminderStatus);
            statusView.setText(statusLabel(status));
            // A paused reminder will resume when access returns. Let the user opt out
            // with the switch, or restore access directly from the status message.
            boolean paused = item.enabled && item.canEnable(now)
                    && (status == ReminderItem.Status.ALARM_BLOCKED
                    || status == ReminderItem.Status.NOTIFICATIONS_BLOCKED);
            if (paused) {
                statusView.setText(getString(R.string.reminder_restore_access, statusView.getText()));
                statusView.setTextColor(getColor(R.color.member_teal));
                statusView.setMinHeight(Math.round(48 * getResources().getDisplayMetrics().density));
                statusView.setGravity(android.view.Gravity.CENTER_VERTICAL);
                statusView.setOnClickListener(v -> beginEnable(item.id));
            }
            CompoundButton toggle = row.findViewById(R.id.reminderToggle);
            toggle.setChecked(status == ReminderItem.Status.ON || paused);
            toggle.setEnabled(item.canEnable(now));
            toggle.setContentDescription(getString(R.string.reminder_toggle, title, details));
            toggle.setOnCheckedChangeListener((button, on) -> {
                if (on) beginEnable(item.id);
                else disable(item.id);
            });
            View delete = row.findViewById(R.id.deleteReminder);
            delete.setContentDescription(getString(R.string.reminder_delete, title, details));
            delete.setOnClickListener(v -> remove(item.id));
            rows.addView(row);
            if (item.canEnable(now)) next = Math.min(next, item.notificationAtMillis());
        }
        if (next != Long.MAX_VALUE) rows.postDelayed(refresh, Math.max(1, next - System.currentTimeMillis()));
    }

    private int statusLabel(ReminderItem.Status status) {
        switch (status) {
            case ON: return R.string.reminder_on;
            case OFF: return R.string.reminder_off;
            case DELIVERED: return R.string.reminder_delivered;
            case ALARM_BLOCKED: return R.string.reminder_alarm_blocked;
            case NOTIFICATIONS_BLOCKED: return R.string.reminder_notifications_blocked;
            case FAILED: return R.string.reminder_failed;
            default: return R.string.reminder_expired;
        }
    }

    private void disable(int id) {
        ReminderItem item = ReminderStore.find(this, id);
        if (item != null && item.canEnable(System.currentTimeMillis())) {
            item.enabled = false;
            item.scheduleFailed = false;
            if (ReminderStore.upsert(this, item)) ReminderScheduler.cancel(this, id);
            else message(R.string.reminder_store_error);
        }
        render();
    }

    private void remove(int id) {
        if (ReminderStore.delete(this, id)) {
            ReminderScheduler.cancel(this, id);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.cancel(id);
        } else {
            message(R.string.reminder_store_error);
        }
        render();
    }

    private void message(int text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
