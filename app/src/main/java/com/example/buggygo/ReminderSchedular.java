package com.example.buggygo;

import android.app.AlarmManager;
import android.app.PendingIntent;

import android.content.Context;
import android.content.Intent;

import android.os.Build;

public final class ReminderSchedular {

    private ReminderSchedular() {

    }


    // Check exact alarm permission

    public static boolean canUseExactAlarm(
            Context context) {

        if (Build.VERSION.SDK_INT
                < Build.VERSION_CODES.S) {

            return true;
        }

        AlarmManager alarm =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        return alarm != null
                && alarm.canScheduleExactAlarms();
    }


    // Create PendingIntent for each Reminder

    private static PendingIntent pendingIntent(
            Context context,
            int id) {

        Intent intent = new Intent(
                context,
                ReminderReceiver.class
        );

        intent.setAction(
                context.getPackageName()
                        + ".BUGGY_REMINDER"
        );

        intent.putExtra("reminder_id", id);

        int flags =
                PendingIntent.FLAG_UPDATE_CURRENT;

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.M) {

            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        return PendingIntent.getBroadcast(
                context,
                id,
                intent,
                flags
        );
    }


    // Schedule Reminder

    public static boolean schedule(
            Context context,
            ReminderItem reminder) {

        if (reminder.notificationAtMillis()
                <= System.currentTimeMillis()) {

            return false;
        }

        if (!canUseExactAlarm(context)) {

            return false;
        }

        AlarmManager alarm =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        if (alarm == null) {

            return false;
        }

        try {

            if (Build.VERSION.SDK_INT
                    >= Build.VERSION_CODES.M) {

                alarm.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminder.notificationAtMillis(),
                        pendingIntent(context, reminder.id)
                );

            } else {

                alarm.setExact(
                        AlarmManager.RTC_WAKEUP,
                        reminder.notificationAtMillis(),
                        pendingIntent(context, reminder.id)
                );
            }

            return true;

        } catch (SecurityException e) {

            android.util.Log.w(
                    "ReminderScheduler",
                    "Exact alarm not permitted",
                    e
            );

            return false;
        }
    }


    // Cancel Reminder

    public static void cancel(
            Context context,
            int id) {

        AlarmManager alarm =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        PendingIntent pending =
                pendingIntent(context, id);

        if (alarm != null) {

            alarm.cancel(pending);
        }

        pending.cancel();
    }


    // Restore reminders after reboot

    public static void rescheduleFuture(
            Context context) {

        for (ReminderItem reminder :
                ReminderStore.getAll(context)) {

            if (reminder.enabled
                    && !reminder.delivered) {

                if (reminder.notificationAtMillis()
                        > System.currentTimeMillis()) {

                    schedule(context, reminder);

                } else {

                    reminder.enabled = false;

                    ReminderStore.upsert(
                            context,
                            reminder
                    );
                }
            }
        }
    }
}