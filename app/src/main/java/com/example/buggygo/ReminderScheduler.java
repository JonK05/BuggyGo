package com.example.buggygo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public final class ReminderScheduler {
    private ReminderScheduler() {}

    public static boolean canUseExactAlarm(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        return alarms != null && (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || alarms.canScheduleExactAlarms());
    }

    private static PendingIntent pendingIntent(Context context, int id, int flags) {
        // Preserve the identity of pending alarms installed by previous versions.
        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction(context.getPackageName() + ".BUGGY_REMINDER")
                .putExtra("reminder_id", id);
        return PendingIntent.getBroadcast(context, id, intent, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private static boolean schedule(Context context, ReminderItem item) {
        if (!item.canEnable(System.currentTimeMillis()) || !canUseExactAlarm(context)) return false;
        try {
            context.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, item.notificationAtMillis(),
                    pendingIntent(context, item.id, PendingIntent.FLAG_UPDATE_CURRENT));
            return true;
        } catch (SecurityException | IllegalStateException e) {
            Log.w("ReminderScheduler", "Unable to register reminder", e);
            return false;
        }
    }

    // All callers run on the main thread, including the alarm and permission receivers.
    // Reuse the ID of an identical reminder so Android replaces its existing alarm.
    static boolean enable(Context context, ReminderItem item) {
        if (item.id == 0) {
            for (ReminderItem saved : ReminderStore.getAll(context)) {
                if (item.matches(saved)) {
                    if (saved.delivered) return false;
                    // Keep the alarm identity but use the current timetable spelling and time.
                    item.id = saved.id;
                    break;
                }
            }
        }
        if (!item.canEnable(System.currentTimeMillis()) || !ReminderReceiver.notificationsAllowed(context)) {
            return false;
        }
        if (item.id == 0) item.id = ReminderStore.nextId(context);
        item.enabled = true;
        item.deliveryBlocked = false;
        item.scheduleFailed = !schedule(context, item);
        if (!ReminderStore.upsert(context, item)) {
            cancel(context, item.id);
            return false;
        }
        return !item.scheduleFailed;
    }

    public static void cancel(Context context, int id) {
        PendingIntent pending = pendingIntent(context, id, PendingIntent.FLAG_NO_CREATE);
        if (pending == null) return;
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) alarms.cancel(pending);
        pending.cancel();
    }

    static void rescheduleFuture(Context context) {
        long now = System.currentTimeMillis();
        for (ReminderItem item : ReminderStore.getAll(context)) {
            if (!item.enabled || !item.canEnable(now)) continue;
            boolean failed = !schedule(context, item);
            if (failed != item.scheduleFailed) {
                item.scheduleFailed = failed;
                ReminderStore.upsert(context, item);
            }
        }
    }
}
