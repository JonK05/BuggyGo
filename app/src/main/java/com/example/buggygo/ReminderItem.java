package com.example.buggygo;

import com.example.buggygo.database.CampusStops;

public final class ReminderItem {
    public int id;
    public String stopName;
    public int tripNumber;
    public long scheduledAtMillis;
    public int minutesBefore;
    // Keep the user's choice across temporary loss of alarm access.
    public boolean enabled;
    public boolean delivered;
    public boolean demo;
    public boolean campusTime;
    public boolean scheduleFailed;
    public boolean deliveryBlocked;

    enum Status { ON, OFF, DELIVERED, EXPIRED, ALARM_BLOCKED, NOTIFICATIONS_BLOCKED, FAILED }

    public long notificationAtMillis() {
        return scheduledAtMillis - minutesBefore * 60_000L;
    }

    boolean canEnable(long now) {
        return !delivered && notificationAtMillis() > now;
    }

    boolean matches(ReminderItem other) {
        return demo == other.demo && tripNumber == other.tripNumber
                && CampusStops.canonicalName(stopName).equals(CampusStops.canonicalName(other.stopName))
                && scheduledAtMillis / 60_000L == other.scheduledAtMillis / 60_000L
                && minutesBefore == other.minutesBefore;
    }

    Status status(long now, boolean exactAllowed, boolean notificationsAllowed) {
        if (delivered) return Status.DELIVERED;
        if (deliveryBlocked) return Status.NOTIFICATIONS_BLOCKED;
        if (!canEnable(now)) return Status.EXPIRED;
        if (!enabled) return Status.OFF;
        if (!exactAllowed) return Status.ALARM_BLOCKED;
        if (!notificationsAllowed) return Status.NOTIFICATIONS_BLOCKED;
        return scheduleFailed ? Status.FAILED : Status.ON;
    }
}
