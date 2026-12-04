package com.example.buggygo;

import android.Manifest;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import android.content.pm.PackageManager;

import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID =
            "buggygo_departure_reminders";


    @Override
    public void onReceive(
            Context context,
            Intent intent) {

        int id = intent.getIntExtra(
                "reminder_id",
                -1
        );

        ReminderItem reminder =
                ReminderStore.find(context, id);

        if (reminder == null
                || !reminder.enabled
                || reminder.delivered) {

            return;
        }


        // Do not notify after the scheduled arrival

        if (System.currentTimeMillis()
                > reminder.scheduledAtMillis) {

            reminder.enabled = false;

            ReminderStore.upsert(
                    context,
                    reminder
            );

            return;
        }


        // Check notification permission

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.TIRAMISU) {

            if (context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                reminder.enabled = false;

                ReminderStore.upsert(
                        context,
                        reminder
                );

                return;
            }
        }


        NotificationManager manager =
                (NotificationManager)
                        context.getSystemService(
                                Context.NOTIFICATION_SERVICE
                        );

        if (manager == null) {

            return;
        }


        // Create Notification Channel

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "BuggyGo reminders",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription(
                    "Scheduled buggy boarding reminders"
            );

            manager.createNotificationChannel(channel);
        }


        // Open ReminderActivity when notification is tapped

        Intent open = new Intent(
                context,
                ReminderActivity.class
        );

        open.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        int flags =
                PendingIntent.FLAG_UPDATE_CURRENT;

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.M) {

            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent openPending =
                PendingIntent.getActivity(
                        context,
                        id,
                        open,
                        flags
                );


        // Format arrival time

        String time =
                new SimpleDateFormat(
                        "h:mm a",
                        Locale.getDefault()
                ).format(
                        new Date(reminder.scheduledAtMillis)
                );


        // Build Notification

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O) {

            builder = new Notification.Builder(
                    context,
                    CHANNEL_ID
            );

        } else {

            builder = new Notification.Builder(context);

            builder.setPriority(
                    Notification.PRIORITY_HIGH
            );
        }


        builder
                .setSmallIcon(
                        android.R.drawable.ic_dialog_info
                )
                .setContentTitle(
                        "BuggyGo • Departure reminder"
                )
                .setContentText(
                        "Trip " + reminder.tripNumber
                                + " at " + reminder.stopName
                                + " is scheduled for " + time
                )
                .setAutoCancel(true)
                .setContentIntent(openPending);


        // Display Notification

        manager.notify(
                id,
                builder.build()
        );


        // Update Reminder Status

        reminder.delivered = true;

        reminder.enabled = false;

        ReminderStore.upsert(
                context,
                reminder
        );
    }
}