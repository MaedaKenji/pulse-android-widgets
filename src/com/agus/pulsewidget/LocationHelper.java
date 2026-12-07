package com.agus.pulsewidget;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import java.util.List;
import java.util.Locale;

public class LocationHelper {

    public static boolean hasLocationPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean refreshFromLastKnown(Context context) {
        if (!hasLocationPermission(context)) return false;

        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return false;

        Location best = null;
        String[] providers = {
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
        };

        for (String p : providers) {
            try {
                Location loc = lm.getLastKnownLocation(p);
                if (loc != null) {
                    if (best == null || loc.getTime() > best.getTime()) {
                        best = loc;
                    }
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
            }
        }

        if (best != null) {
            saveLocation(context, best.getLatitude(), best.getLongitude());
            return true;
        }
        return false;
    }

    public static void requestFreshLocation(Context context, Runnable onDone) {
        if (!hasLocationPermission(context)) {
            if (onDone != null) onDone.run();
            return;
        }

        // First grab last known immediately
        refreshFromLastKnown(context);

        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            if (onDone != null) onDone.run();
            return;
        }

        String provider = null;
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                provider = LocationManager.GPS_PROVIDER;
            } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                provider = LocationManager.NETWORK_PROVIDER;
            }
        } catch (Exception ignored) {
        }

        if (provider == null) {
            if (onDone != null) onDone.run();
            return;
        }

        try {
            lm.requestSingleUpdate(provider, new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    if (location != null) {
                        saveLocation(context, location.getLatitude(), location.getLongitude());
                    }
                    if (onDone != null) onDone.run();
                }

                @Override public void onStatusChanged(String p, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String p) {}
                @Override public void onProviderDisabled(String p) {}
            }, Looper.getMainLooper());
        } catch (Exception e) {
            if (onDone != null) onDone.run();
        }
    }

    public static void saveLocation(Context context, double lat, double lon) {
        WidgetPrefs.setLocation(context, lat, lon);
        // Resolve city name asynchronously
        new Thread(() -> {
            String city = resolveCityName(context, lat, lon);
            if (city != null && !city.trim().isEmpty()) {
                WidgetPrefs.setCityName(context, city);
                PrayerWidgetRenderer.updateAll(context);
                DashboardWidgetRenderer.updateAll(context);
            }
            DashboardHelper.fetchWeatherIfNeeded(context, true);
        }).start();
    }

    private static String resolveCityName(Context context, double lat, double lon) {
        try {
            if (!Geocoder.isPresent()) return null;
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> list = geocoder.getFromLocation(lat, lon, 1);
            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                if (a.getSubAdminArea() != null && !a.getSubAdminArea().isEmpty()) {
                    return a.getSubAdminArea().replace("Kota ", "").replace("Kabupaten ", "");
                }
                if (a.getLocality() != null && !a.getLocality().isEmpty()) {
                    return a.getLocality();
                }
                if (a.getAdminArea() != null && !a.getAdminArea().isEmpty()) {
                    return a.getAdminArea();
                }
            }
        } catch (Exception ignored) {
        }
        return String.format(Locale.ROOT, "%.2f, %.2f", lat, lon);
    }
}
