package com.example.buggygo.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "buggy_trips",
        indices = {@Index(value = {"stopName", "operatingDay", "tripNumber"}, unique = true)})
public class BuggyTrip {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull public String stopName;
    @NonNull public String operatingDay;
    public int tripNumber;
    public int hour;
    public int minute;

    public BuggyTrip(@NonNull String stopName, @NonNull String operatingDay,
                     int tripNumber, int hour, int minute) {
        this.stopName = stopName;
        this.operatingDay = operatingDay;
        this.tripNumber = tripNumber;
        this.hour = hour;
        this.minute = minute;
    }

    public String getFormattedTime() {
        int displayHour = hour % 12;
        if (displayHour == 0) displayHour = 12;
        return String.format(java.util.Locale.getDefault(), "%d:%02d %s",
                displayHour, minute, hour < 12 ? "AM" : "PM");
    }
}
