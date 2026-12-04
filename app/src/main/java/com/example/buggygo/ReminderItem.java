package com.example.buggygo;


public class ReminderItem {

    public int id;

    public String stopName;

    public int tripNumber;

    public long scheduledAtMillis;

    public int minutesBefore;

    public boolean enabled;

    public boolean delivered;


    public long notificationAtMillis() {

        return scheduledAtMillis
                - minutesBefore * 60_000L;

    }
}