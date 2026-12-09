package com.example.buggygo;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class ReminderStore {
    // Keep the original preferences and JSON keys for existing installations.
    private static final String PREFS = "buggygo_reminder_demo";
    static final String ITEMS = "reminders";
    private static final String NEXT_ID = "next_id";

    private ReminderStore() {}

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized int nextId(Context context) {
        SharedPreferences prefs = preferences(context);
        int id = prefs.getInt(NEXT_ID, 1);
        prefs.edit().putInt(NEXT_ID, id + 1).apply();
        return id;
    }

    private static JSONArray read(Context context) throws JSONException {
        return new JSONArray(preferences(context).getString(ITEMS, "[]"));
    }

    public static synchronized List<ReminderItem> getAll(Context context) {
        List<ReminderItem> items = new ArrayList<>();
        try {
            JSONArray array = read(context);
            for (int i = 0; i < array.length(); i++) {
                try {
                    JSONObject json = array.getJSONObject(i);
                    ReminderItem item = new ReminderItem();
                    item.id = json.getInt("id");
                    item.stopName = json.getString("stop");
                    item.tripNumber = json.getInt("trip");
                    item.scheduledAtMillis = json.getLong("arrival");
                    item.minutesBefore = json.getInt("before");
                    item.enabled = json.getBoolean("enabled");
                    item.delivered = json.optBoolean("delivered");
                    item.demo = json.optBoolean("demo");
                    // Older records were displayed in the device time zone.
                    item.campusTime = json.optBoolean("campusTime", false);
                    item.scheduleFailed = json.optBoolean("scheduleFailed");
                    item.deliveryBlocked = json.optBoolean("deliveryBlocked");
                    items.add(item);
                } catch (JSONException e) {
                    Log.w("ReminderStore", "Skipping unreadable reminder at " + i, e);
                }
            }
        } catch (JSONException e) {
            Log.e("ReminderStore", "Cannot load reminders", e);
        }
        return items;
    }

    public static ReminderItem find(Context context, int id) {
        for (ReminderItem item : getAll(context)) {
            if (item.id == id) return item;
        }
        return null;
    }

    public static boolean upsert(Context context, ReminderItem item) {
        return update(context, item.id, item);
    }

    public static boolean delete(Context context, int id) {
        return update(context, id, null);
    }

    // Edit just the matching record. Preserve unrelated records even when one cannot be decoded.
    private static synchronized boolean update(Context context, int id, ReminderItem item) {
        try {
            JSONArray array = read(context);
            int index = 0;
            while (index < array.length()) {
                JSONObject json = array.optJSONObject(index);
                if (json != null && json.optInt("id", -1) == id) break;
                index++;
            }
            if (item == null) {
                if (index == array.length()) return true;
                array.remove(index);
            } else {
                JSONObject json = new JSONObject()
                        .put("id", id).put("stop", item.stopName).put("trip", item.tripNumber)
                        .put("arrival", item.scheduledAtMillis).put("before", item.minutesBefore)
                        .put("enabled", item.enabled).put("delivered", item.delivered)
                        .put("demo", item.demo).put("scheduleFailed", item.scheduleFailed)
                        .put("campusTime", item.campusTime)
                        .put("deliveryBlocked", item.deliveryBlocked);
                array.put(index, json);
            }
            return preferences(context).edit().putString(ITEMS, array.toString()).commit();
        } catch (JSONException e) {
            Log.e("ReminderStore", "Cannot update reminders", e);
            return false;
        }
    }
}
