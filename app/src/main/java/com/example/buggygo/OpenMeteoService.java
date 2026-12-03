package com.example.buggygo;

import java.util.List;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class OpenMeteoService {

    public static class WeatherResponse {
        public CurrentWeather current;
        public DailyWeather daily;
    }

    public static class CurrentWeather {
        public double precipitation;
        public int weather_code;
    }

    public static class DailyWeather {
        public List<Integer> precipitation_probability_max;
    }

    public interface OpenMeteoApi {
        @GET("v1/forecast")
        Call<WeatherResponse> getForecast(
                @Query("latitude") double lat,
                @Query("longitude") double lon,
                @Query("current") String current,
                @Query("daily") String daily,
                @Query("timezone") String timezone
        );
    }

    private static OpenMeteoApi apiInstance;

    public static OpenMeteoApi getApi() {
        if (apiInstance == null) {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("https://api.open-meteo.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            apiInstance = retrofit.create(OpenMeteoApi.class);
        }
        return apiInstance;
    }
}