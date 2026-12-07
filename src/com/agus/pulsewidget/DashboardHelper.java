package com.agus.pulsewidget;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class DashboardHelper {

    private static long lastRxBytes = -1;
    private static long lastRxTimeMs = 0;
    private static float lastSpeedMbps = 0f;
    private static long lastWeatherFetchMs = 0;
    private static volatile boolean weatherFetching = false;

    public static class Telemetry {
        public int batteryPct = 0;
        public boolean isCharging = false;
        public int storageUsedPct = 0;
        public int ramUsedPct = 0;
        public float speedMbps = 0f;
        public String speedLabel = "0.0";
        public String speedUnit = "Mbps";
        public float batteryTempC = 32f;
    }

    public static Telemetry readTelemetry(Context context) {
        Telemetry t = new Telemetry();

        // Battery
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);
        if (batteryStatus != null) {
            int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) {
                t.batteryPct = Math.round(level * 100f / scale);
            }
            int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            t.isCharging = (status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL);
            int tempTenths = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320);
            t.batteryTempC = tempTenths / 10f;
        }

        // Internal Storage
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long total = stat.getTotalBytes();
            long avail = stat.getAvailableBytes();
            if (total > 0) {
                t.storageUsedPct = (int) Math.round(((double) (total - avail) / (double) total) * 100.0);
            }
        } catch (Exception ignored) {
        }

        // RAM usage
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                if (mi.totalMem > 0) {
                    t.ramUsedPct = (int) Math.round(((double) (mi.totalMem - mi.availMem) / (double) mi.totalMem) * 100.0);
                }
            }
        } catch (Exception ignored) {
        }

        // Network throughput (TrafficStats delta)
        long rx = TrafficStats.getTotalRxBytes();
        long now = SystemClock.elapsedRealtime();
        if (rx != TrafficStats.UNSUPPORTED) {
            if (lastRxBytes >= 0 && now > lastRxTimeMs) {
                long deltaBytes = Math.max(0, rx - lastRxBytes);
                double sec = (now - lastRxTimeMs) / 1000.0;
                double bytesPerSec = deltaBytes / sec;
                double mbps = (bytesPerSec * 8.0) / 1_000_000.0;
                lastSpeedMbps = (float) mbps;
            }
            lastRxBytes = rx;
            lastRxTimeMs = now;
        }

        t.speedMbps = lastSpeedMbps;
        if (lastSpeedMbps >= 1.0f) {
            t.speedLabel = String.format(Locale.ROOT, "%.1f", lastSpeedMbps);
            t.speedUnit = "Mbps";
        } else {
            double kbps = (lastSpeedMbps * 1000.0) / 8.0; // KB/s
            t.speedLabel = String.format(Locale.ROOT, "%.0f", kbps);
            t.speedUnit = "KB/s";
        }

        return t;
    }

    public static void fetchWeatherIfNeeded(Context context, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && (now - lastWeatherFetchMs < 20 * 60 * 1000L) && WidgetPrefs.hasWeather(context)) {
            return;
        }
        if (weatherFetching) return;
        weatherFetching = true;

        new Thread(() -> {
            try {
                if (!WidgetPrefs.hasLocation(context)) {
                    LocationHelper.refreshFromLastKnown(context);
                }
                double lat = WidgetPrefs.getLat(context);
                double lon = WidgetPrefs.getLon(context);

                String urlStr = String.format(Locale.ROOT,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day",
                        lat, lon);
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestMethod("GET");

                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject root = new JSONObject(sb.toString());
                    JSONObject cur = root.getJSONObject("current");
                    int temp = (int) Math.round(cur.getDouble("temperature_2m"));
                    int code = cur.getInt("weather_code");
                    boolean isDay = cur.optInt("is_day", 1) == 1;

                    WidgetPrefs.setWeather(context, temp, code, isDay);
                    lastWeatherFetchMs = System.currentTimeMillis();
                    DashboardWidgetRenderer.updateAll(context);
                }
                conn.disconnect();
            } catch (Exception ignored) {
            } finally {
                weatherFetching = false;
            }
        }).start();
    }

    public static String weatherCodeToLabel(int code) {
        if (code == 0) return "Clear Sky";
        if (code == 1) return "Mostly Clear";
        if (code == 2) return "Partly Cloudy";
        if (code == 3) return "Overcast";
        if (code == 45 || code == 48) return "Foggy";
        if (code >= 51 && code <= 57) return "Drizzle";
        if (code >= 61 && code <= 67) return "Rainy";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Showers";
        if (code >= 95) return "Thunderstorm";
        return "Cloudy";
    }
}
