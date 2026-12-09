package com.example.buggygo.database;

import android.content.Context;
import androidx.annotation.WorkerThread;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {BuggyTrip.class}, version = 2, exportSchema = false)
public abstract class BuggyDatabase extends RoomDatabase {
    private static volatile BuggyDatabase INSTANCE;
    public abstract BuggyTripDao buggyTripDao();

    /** Either the planner or favourites can be the first screen to read the timetable. */
    @WorkerThread
    public void ensureTimetable() {
        runInTransaction(() -> DatabaseSeeder.seedIfEmpty(buggyTripDao()));
    }

    public static BuggyDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (BuggyDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    BuggyDatabase.class,
                                    "buggygo_database")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
