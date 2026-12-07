package com.agus.pulsewidget;

import android.content.Context;
import android.content.SharedPreferences;

public class WidgetPrefs {
    public static final int STYLE_MATERIAL_YOU = 0;
    public static final int STYLE_NOTHING = 1;
    public static final int STYLE_GLASS = 2;
    public static final int STYLE_MONET = 3;

    private static final String PREFS_NAME = "pulse_widget_prefs";
    private static final String KEY_STYLE = "widget_style";
    private static final String KEY_LAT = "gps_lat";
    private static final String KEY_LON = "gps_lon";
    private static final String KEY_HAS_LOC = "gps_has_loc";
    private static final String KEY_CITY = "gps_city";
    private static final String KEY_WEATHER_TEMP = "weather_temp";
    private static final String KEY_WEATHER_CODE = "weather_code";
    private static final String KEY_WEATHER_DAY = "weather_day";
    private static final String KEY_HAS_WEATHER = "has_weather";
    private static final String KEY_DASH_MODE_PREFIX = "dash_mode_";
    public static final int DASH_MODE_V1 = 1;
    public static final int DASH_MODE_V2 = 2;

    public static int getStyle(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_STYLE, STYLE_MONET);
    }

    public static void setStyle(Context context, int style) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_STYLE, style).apply();
    }

    public static void setLocation(Context context, double lat, double lon) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putFloat(KEY_LAT, (float) lat)
                .putFloat(KEY_LON, (float) lon)
                .putBoolean(KEY_HAS_LOC, true)
                .apply();
    }

    public static boolean hasLocation(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_HAS_LOC, false);
    }

    public static double getLat(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getFloat(KEY_LAT, -6.2088f); // fallback Jakarta
    }

    public static double getLon(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getFloat(KEY_LON, 106.8456f);
    }

    public static void setCityName(Context context, String city) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CITY, city).apply();
    }

    public static String getCityName(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CITY, "GPS Location");
    }

    public static void setWeather(Context context, int tempC, int code, boolean isDay) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putInt(KEY_WEATHER_TEMP, tempC)
                .putInt(KEY_WEATHER_CODE, code)
                .putBoolean(KEY_WEATHER_DAY, isDay)
                .putBoolean(KEY_HAS_WEATHER, true)
                .apply();
    }

    public static boolean hasWeather(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HAS_WEATHER, false);
    }

    public static int getWeatherTemp(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_WEATHER_TEMP, 29);
    }

    public static int getWeatherCode(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_WEATHER_CODE, 2);
    }

    public static boolean isWeatherDay(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_WEATHER_DAY, true);
    }

    public static void setDashboardModeForId(Context context, int appWidgetId, int mode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_DASH_MODE_PREFIX + appWidgetId, mode)
                .apply();
    }

    public static int getDashboardModeForId(Context context, int appWidgetId, int defaultMode) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_DASH_MODE_PREFIX + appWidgetId, defaultMode);
    }
}
