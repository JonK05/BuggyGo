package com.example.buggygo;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

public class ReminderReceiver extends BroadcastReceiver {
    static final String CHANNEL_ID = "buggygo_departure_reminders";

    static boolean notificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || !manager.areNotificationsEnabled()) return false;
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL_ID);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    static Intent openIntent(Context context, ReminderItem item) {
        return ReminderActivity.forTrip(context, item.stopName, item.tripNumber, item.scheduledAtMillis)
                .putExtra(ReminderActivity.EXTRA_DEMO, item.demo)
                .putExtra(ReminderActivity.EXTRA_CAMPUS_TIME, item.campusTime)
                .putExtra(ReminderActivity.EXTRA_MINUTES, item.minutesBefore)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    @Override public void onReceive(Context context, Intent intent) {
        ReminderItem item = ReminderStore.find(context, intent.getIntExtra("reminder_id", -1));
        if (item == null || !item.enabled || item.delivered) return;
        long now = System.currentTimeMillis();
        if (now < item.notificationAtMillis()) return;
        item.enabled = false;
        if (now <= item.scheduledAtMillis) {
            item.delivered = post(context, item);
            item.deliveryBlocked = !item.delivered;
        }
        if (!ReminderStore.upsert(context, item)) {
            Log.e("ReminderReceiver", "Could not save reminder delivery status");
        }
    }

    // notificationsAllowed checks POST_NOTIFICATIONS, app settings and channel importance.
    @SuppressLint("MissingPermission")
    private boolean post(Context context, ReminderItem item) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return false;
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_HIGH));
        if (!notificationsAllowed(context)) return false;
        PendingIntent open = PendingIntent.getActivity(context, item.id, openIntent(context, item),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String time = ReminderTimes.time(context, item.scheduledAtMillis, item.campusTime);
        if (item.campusTime) time = context.getString(R.string.reminder_campus_time, time);
        String message = context.getString(R.string.reminder_message, item.tripNumber, item.stopName, time);
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(context.getString(item.demo ? R.string.reminder_demo_title : R.string.reminder_title))
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(open)
                .build();
        try {
            manager.notify(item.id, notification);
            return true;
        } catch (SecurityException denied) {
            Log.w("ReminderReceiver", "Notification access changed", denied);
            return false;
        }
    }
}
