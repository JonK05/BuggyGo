package com.example.buggygo.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface BuggyTripDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<BuggyTrip> trips);

    @Query("SELECT DISTINCT stopName FROM buggy_trips ORDER BY stopName")
    List<String> getAllStops();

    @Query("SELECT * FROM buggy_trips")
    List<BuggyTrip> getAllTrips();

    @Query("SELECT * FROM buggy_trips " +
            "WHERE stopName = :stop AND operatingDay = :day " +
            "AND ((:morning = 1 AND hour < 12) OR (:morning = 0 AND hour >= 12)) " +
            "ORDER BY hour, minute")
    List<BuggyTrip> getFilteredTrips(String stop, String day, int morning);

    @Query("SELECT * FROM buggy_trips WHERE stopName = :stop AND operatingDay = :day ORDER BY hour, minute")
    List<BuggyTrip> getTripsForStopDay(String stop, String day);

    @Query("SELECT * FROM buggy_trips WHERE operatingDay = :day ORDER BY tripNumber")
    List<BuggyTrip> getTripsForDay(String day);

    @Query("SELECT COUNT(*) FROM buggy_trips")
    int getTripCount();

    @Query("DELETE FROM buggy_trips")
    void deleteAll();
}
