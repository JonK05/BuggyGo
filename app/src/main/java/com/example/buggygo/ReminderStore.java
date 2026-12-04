package com.example.buggygo;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class ReminderStore {

    private static final String PREFS =
            "buggygo_reminder_demo";

    private static final String ITEMS =
            "reminders";

    private static final String NEXT_ID =
            "next_id";


    private ReminderStore() {

    }


    // Generate unique Reminder ID

    public static synchronized int nextId(Context context) {

        SharedPreferences preferences =
                context.getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );

        int id = preferences.getInt(NEXT_ID, 1);

        preferences.edit()
                .putInt(NEXT_ID, id + 1)
                .apply();

        return id;
    }


    // Retrieve all reminders

    public static synchronized List<ReminderItem> getAll(
            Context context) {

        String raw =
                context.getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                ).getString(ITEMS, "[]");

        List<ReminderItem> items =
                new ArrayList<>();

        try {

            JSONArray array = new JSONArray(raw);

            for (int i = 0; i < array.length(); i++) {

                JSONObject object =
                        array.getJSONObject(i);

                ReminderItem reminder =
                        new ReminderItem();

                reminder.id =
                        object.getInt("id");

                reminder.stopName =
                        object.getString("stop");

                reminder.tripNumber =
                        object.getInt("trip");

                reminder.scheduledAtMillis =
                        object.getLong("arrival");

                reminder.minutesBefore =
                        object.getInt("before");

                reminder.enabled =
                        object.getBoolean("enabled");

                reminder.delivered =
                        object.optBoolean(
                                "delivered",
                                false
                        );

                items.add(reminder);
            }

        } catch (JSONException e) {

            android.util.Log.e(
                    "ReminderStore",
                    "Cannot load reminders",
                    e
            );
        }

        return items;
    }


    // Find Reminder by ID

    public static synchronized ReminderItem find(
            Context context,
            int id) {

        for (ReminderItem reminder : getAll(context)) {

            if (reminder.id == id) {

                return reminder;
            }
        }

        return null;
    }


    // Insert or Update Reminder

    public static synchronized void upsert(
            Context context,
            ReminderItem reminder) {

        List<ReminderItem> all =
                getAll(context);

        boolean found = false;

        for (int i = 0; i < all.size(); i++) {

            if (all.get(i).id == reminder.id) {

                all.set(i, reminder);

                found = true;

                break;
            }
        }

        if (!found) {

            all.add(reminder);
        }

        save(context, all);
    }


    // Delete Reminder

    public static synchronized void delete(
            Context context,
            int id) {

        List<ReminderItem> all =
                getAll(context);

        for (int i = all.size() - 1; i >= 0; i--) {

            if (all.get(i).id == id) {

                all.remove(i);
            }
        }

        save(context, all);
    }


    // Save reminders into SharedPreferences

    private static void save(
            Context context,
            List<ReminderItem> items) {

        JSONArray array = new JSONArray();

        try {

            for (ReminderItem reminder : items) {

                JSONObject object =
                        new JSONObject();

                object.put("id", reminder.id);

                object.put("stop", reminder.stopName);

                object.put("trip", reminder.tripNumber);

                object.put(
                        "arrival",
                        reminder.scheduledAtMillis
                );

                object.put(
                        "before",
                        reminder.minutesBefore
                );

                object.put(
                        "enabled",
                        reminder.enabled
                );

                object.put(
                        "delivered",
                        reminder.delivered
                );

                array.put(object);
            }

            context.getSharedPreferences(
                            PREFS,
                            Context.MODE_PRIVATE
                    ).edit()
                    .putString(ITEMS, array.toString())
                    .commit();

        } catch (JSONException e) {

            android.util.Log.e(
                    "ReminderStore",
                    "Cannot save reminders",
                    e
            );
        }
    }
}