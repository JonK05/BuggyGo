package com.example.buggygo;

import android.content.Context;
import android.text.format.DateFormat;

import com.example.buggygo.member3.BuggySchedule;

import java.util.Date;
import java.util.TimeZone;

final class ReminderTimes {
    private ReminderTimes() {}

    static String time(Context context, long millis, boolean campus) {
        return format(DateFormat.getTimeFormat(context), millis, campus);
    }

    static String date(Context context, long millis, boolean campus) {
        String date = format(DateFormat.getMediumDateFormat(context), millis, campus);
        return campus ? context.getString(R.string.reminder_campus_time, date) : date;
    }

    private static String format(java.text.DateFormat format, long millis, boolean campus) {
        if (campus) format.setTimeZone(TimeZone.getTimeZone(BuggySchedule.CAMPUS_ZONE));
        return format.format(new Date(millis));
    }
}
