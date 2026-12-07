package com.agus.pulsewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardWidgetRenderer {

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName comp1 = new ComponentName(context, PulseDashboardWidgetProvider.class);
        ComponentName comp2 = new ComponentName(context, PulseDashboardV2WidgetProvider.class);
        int[] ids1 = manager.getAppWidgetIds(comp1);
        int[] ids2 = manager.getAppWidgetIds(comp2);

        boolean has1 = ids1 != null && ids1.length > 0;
        boolean has2 = ids2 != null && ids2.length > 0;
        if (!has1 && !has2) return;

        DashboardHelper.fetchWeatherIfNeeded(context, false);
        DashboardHelper.Telemetry t = DashboardHelper.readTelemetry(context);
        int style = WidgetPrefs.getStyle(context);

        RemoteViews views1 = null;
        RemoteViews views2 = null;

        if (has1) {
            for (int id : ids1) {
                int mode = WidgetPrefs.getDashboardModeForId(context, id, WidgetPrefs.DASH_MODE_V1);
                if (mode == WidgetPrefs.DASH_MODE_V2) {
                    if (views2 == null) views2 = buildV2Views(context, t, style);
                    manager.updateAppWidget(id, views2);
                } else {
                    if (views1 == null) views1 = buildViews(context, t, style);
                    manager.updateAppWidget(id, views1);
                }
            }
        }
        if (has2) {
            for (int id : ids2) {
                int mode = WidgetPrefs.getDashboardModeForId(context, id, WidgetPrefs.DASH_MODE_V2);
                if (mode == WidgetPrefs.DASH_MODE_V1) {
                    if (views1 == null) views1 = buildViews(context, t, style);
                    manager.updateAppWidget(id, views1);
                } else {
                    if (views2 == null) views2 = buildV2Views(context, t, style);
                    manager.updateAppWidget(id, views2);
                }
            }
        }
    }

    private static RemoteViews buildV2Views(Context context, DashboardHelper.Telemetry t, int style) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_dashboard_v2);

        int[] tileBgIds = {
                R.id.bg_v2_tile_left,
                R.id.bg_v2_tile_right
        };

        int warmAccent;
        int ringAccent;
        int trackColor = 0xFF2C2B29;
        if (style == WidgetPrefs.STYLE_MONET) {
            MonetColors m = MonetColors.from(context);
            // Floating pure matte dark tiles directly on wallpaper (no outer whiteish box)
            views.setViewVisibility(R.id.bg_surface, android.view.View.GONE);
            for (int id : tileBgIds) {
                views.setImageViewResource(id, R.drawable.bg_bento_tile_matte);
                views.setInt(id, "setColorFilter", m.tileSurface);
            }
            warmAccent = m.accent;
            ringAccent = m.accentSoft;
            trackColor = m.trackDark;
        } else if (style == WidgetPrefs.STYLE_NOTHING) {
            views.setViewVisibility(R.id.bg_surface, android.view.View.GONE);
            for (int id : tileBgIds) {
                views.setImageViewResource(id, R.drawable.bg_bento_tile_matte);
                views.setInt(id, "setColorFilter", 0xFF141414);
            }
            warmAccent = 0xFFD71921;
            ringAccent = 0xFFFFFFFF;
            trackColor = 0xFF282828;
        } else if (style == WidgetPrefs.STYLE_GLASS) {
            views.setViewVisibility(R.id.bg_surface, android.view.View.VISIBLE);
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card_glass);
            views.setInt(R.id.bg_surface, "setColorFilter", 0);
            for (int id : tileBgIds) {
                views.setImageViewResource(id, R.drawable.bg_bento_tile);
                views.setInt(id, "setColorFilter", 0);
            }
            warmAccent = 0xFFA89F91;
            ringAccent = 0xFF5EEAD4;
            trackColor = 0x2EFFFFFF;
        } else {
            // Unified Material You across all widgets
            MonetColors m = MonetColors.materialYou(context);
            views.setViewVisibility(R.id.bg_surface, android.view.View.GONE);
            for (int id : tileBgIds) {
                views.setImageViewResource(id, R.drawable.bg_bento_tile_matte);
                views.setInt(id, "setColorFilter", m.tileSurface);
            }
            warmAccent = m.accent;
            ringAccent = m.accentSoft;
            trackColor = m.trackDark;
        }

        // Bold Clock Hero + Compact Date (Mon 07 Dec)
        Date now = new Date();
        views.setTextViewText(R.id.txt_v2_weekday, new SimpleDateFormat("EEE", Locale.ENGLISH).format(now));
        views.setTextViewText(R.id.txt_v2_month, new SimpleDateFormat("MMM", Locale.ENGLISH).format(now));
        views.setTextViewText(R.id.txt_v2_day, new SimpleDateFormat("dd", Locale.ENGLISH).format(now));
        views.setTextColor(R.id.txt_v2_weekday, warmAccent);
        views.setTextColor(R.id.txt_v2_month, warmAccent);
        views.setTextColor(R.id.txt_v2_clock, 0xFFFFFFFF);
        views.setTextColor(R.id.lbl_v2_storage, warmAccent);
        views.setTextColor(R.id.lbl_v2_ram, warmAccent);
        views.setTextColor(R.id.lbl_v2_temp, warmAccent);

        // GPS Weather
        int tempC = WidgetPrefs.getWeatherTemp(context);
        int wCode = WidgetPrefs.getWeatherCode(context);
        boolean isDay = WidgetPrefs.isWeatherDay(context);
        String city = WidgetPrefs.getCityName(context);

        views.setTextViewText(R.id.txt_v2_temp, tempC + "°");
        views.setTextViewText(R.id.txt_v2_cond, DashboardHelper.weatherCodeToLabel(wCode));
        views.setTextViewText(R.id.txt_v2_city, city != null ? city.toUpperCase(Locale.ROOT) : "GPS");
        views.setTextColor(R.id.txt_v2_city, warmAccent);
        views.setImageViewBitmap(R.id.img_v2_weather_icon, drawWeatherIcon(wCode, isDay));

        // Row 2: Storage, RAM & Temp (all 3 rings on 2nd row inside right 2x2 box)
        views.setTextViewText(R.id.txt_v2_storage, t.storageUsedPct + "%");
        views.setImageViewBitmap(R.id.img_v2_storage_pie, drawStorageDonut(t.storageUsedPct, ringAccent, trackColor));

        views.setTextViewText(R.id.txt_v2_ram, t.ramUsedPct + "%");
        views.setImageViewBitmap(R.id.img_v2_ram_ring, drawStorageDonut(t.ramUsedPct, warmAccent, trackColor));

        views.setTextViewText(R.id.txt_v2_temp_dev, String.format(Locale.ROOT, "%.0f°", t.batteryTempC));
        int tempPct = Math.max(15, Math.min(95, Math.round((t.batteryTempC - 18f) * 2.5f)));
        views.setImageViewBitmap(R.id.img_v2_temp_ring, drawStorageDonut(tempPct, ringAccent, trackColor));

        // Tap weather tile -> force refresh GPS + weather
        Intent refreshIntent = new Intent(context, MediaControlReceiver.class);
        refreshIntent.setAction(MediaControlReceiver.ACTION_REFRESH_DASHBOARD);
        PendingIntent refreshPi = PendingIntent.getBroadcast(
                context, 203, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.tile_v2_weather, refreshPi);

        // Tap outer root -> open Pulse app on Dashboard tab
        Intent appIntent = new Intent(context, MainActivity.class);
        appIntent.putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_DASHBOARD);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent appPi = PendingIntent.getActivity(
                context, 204, appIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.dashboard_v2_root, appPi);

        return views;
    }

    private static RemoteViews buildViews(Context context, DashboardHelper.Telemetry t, int style) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_dashboard);

        int primaryAccent;
        int secondaryAccent;
        int trackColor = 0x2EFFFFFF;
        if (style == WidgetPrefs.STYLE_MONET) {
            MonetColors m = MonetColors.from(context);
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", m.tileSurface);
            primaryAccent = m.accentSoft;
            secondaryAccent = m.accent;
            trackColor = m.trackDark;
        } else if (style == WidgetPrefs.STYLE_NOTHING) {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", 0xFF111111);
            primaryAccent = 0xFFD71921;
            secondaryAccent = 0xFFFFFFFF;
            trackColor = 0xFF282828;
        } else if (style == WidgetPrefs.STYLE_GLASS) {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card_glass);
            views.setInt(R.id.bg_surface, "setColorFilter", 0);
            primaryAccent = 0xFF5EEAD4;
            secondaryAccent = 0xFF60A5FA;
        } else {
            MonetColors m = MonetColors.materialYou(context);
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", m.tileSurface);
            primaryAccent = m.accentSoft;
            secondaryAccent = m.accent;
            trackColor = m.trackDark;
        }

        // GPS Weather
        int tempC = WidgetPrefs.getWeatherTemp(context);
        int wCode = WidgetPrefs.getWeatherCode(context);
        boolean isDay = WidgetPrefs.isWeatherDay(context);
        String city = WidgetPrefs.getCityName(context);

        views.setTextViewText(R.id.txt_temp, tempC + "°");
        views.setTextViewText(R.id.txt_weather_cond, DashboardHelper.weatherCodeToLabel(wCode));
        views.setTextViewText(R.id.txt_weather_city, city);
        views.setImageViewBitmap(R.id.img_weather_icon, drawWeatherIcon(wCode, isDay));

        // Speedometer Gauge
        views.setTextViewText(R.id.txt_speed_val, t.speedLabel);
        views.setTextViewText(R.id.txt_speed_unit, t.speedUnit);
        float speedFrac = Math.min(1f, (float) (Math.log1p(t.speedMbps * 2.5) / Math.log1p(50.0)));
        views.setImageViewBitmap(R.id.img_speed_gauge, drawSpeedGauge(speedFrac, primaryAccent));

        // Date
        Date now = new Date();
        views.setTextViewText(R.id.txt_day_num, new SimpleDateFormat("d", Locale.ENGLISH).format(now));
        views.setTextViewText(R.id.txt_day_name, new SimpleDateFormat("EEE", Locale.ENGLISH).format(now));

        // Battery
        views.setTextViewText(R.id.txt_battery, t.batteryPct + "%");
        views.setImageViewBitmap(R.id.img_battery_bar, drawBatteryPill(t.batteryPct, t.isCharging, primaryAccent));

        // Storage Pie
        views.setTextViewText(R.id.txt_storage, t.storageUsedPct + "%");
        views.setImageViewBitmap(R.id.img_storage_pie, drawStorageDonut(t.storageUsedPct, secondaryAccent, trackColor));

        // RAM Ring
        views.setTextViewText(R.id.txt_ram, t.ramUsedPct + "%");
        views.setImageViewBitmap(R.id.img_ram_ring, drawRamRing(t.ramUsedPct, secondaryAccent, trackColor));

        // Device Temp Wave
        views.setTextViewText(R.id.txt_temp_dev, String.format(Locale.ROOT, "%.0f°C", t.batteryTempC));
        float tempFrac = Math.max(0.2f, Math.min(0.88f, (t.batteryTempC - 20f) / 30f));
        views.setImageViewBitmap(R.id.img_temp_wave, drawWaveChart(tempFrac, primaryAccent));

        // Tap weather tile -> force refresh GPS + weather
        Intent refreshIntent = new Intent(context, MediaControlReceiver.class);
        refreshIntent.setAction(MediaControlReceiver.ACTION_REFRESH_DASHBOARD);
        PendingIntent refreshPi = PendingIntent.getBroadcast(
                context, 201, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.tile_weather, refreshPi);
        views.setOnClickPendingIntent(R.id.tile_speed, refreshPi);

        // Tap outer root -> open Pulse app on Dashboard tab
        Intent appIntent = new Intent(context, MainActivity.class);
        appIntent.putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_DASHBOARD);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent appPi = PendingIntent.getActivity(
                context, 202, appIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.dashboard_root, appPi);

        return views;
    }

    private static Bitmap drawSpeedGauge(float fraction, int accentColor) {
        int size = 220;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(16f);

        RectF arcRect = new RectF(24, 24, size - 24, size - 24);
        // Track arc (220 deg sweep starting at 160 deg)
        p.setColor(0x33FFFFFF);
        c.drawArc(arcRect, 160f, 220f, false, p);

        // Active glowing arc
        float sweep = Math.max(6f, 220f * fraction);
        p.setColor(accentColor);
        c.drawArc(arcRect, 160f, sweep, false, p);

        // Subtle inner ticks
        Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tickPaint.setColor(0x55FFFFFF);
        tickPaint.setStrokeWidth(3f);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        float cx = size / 2f;
        float cy = size / 2f;
        for (int i = 0; i <= 10; i++) {
            double ang = Math.toRadians(160.0 + i * 22.0);
            float r1 = 62f;
            float r2 = 70f;
            c.drawLine(
                    cx + (float) (Math.cos(ang) * r1), cy + (float) (Math.sin(ang) * r1),
                    cx + (float) (Math.cos(ang) * r2), cy + (float) (Math.sin(ang) * r2),
                    tickPaint);
        }

        // Needle
        double needleAng = Math.toRadians(160.0 + sweep);
        Paint needle = new Paint(Paint.ANTI_ALIAS_FLAG);
        needle.setColor(0xE6FFFFFF);
        needle.setStrokeWidth(6f);
        needle.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(cx, cy, cx + (float) (Math.cos(needleAng) * 56f), cy + (float) (Math.sin(needleAng) * 56f), needle);

        Paint hub = new Paint(Paint.ANTI_ALIAS_FLAG);
        hub.setColor(accentColor);
        c.drawCircle(cx, cy, 9f, hub);

        return bmp;
    }

    private static Bitmap drawBatteryPill(int pct, boolean charging, int accentColor) {
        int w = 120, h = 44;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Body
        p.setColor(0x33FFFFFF);
        c.drawRoundRect(new RectF(2, 4, w - 12, h - 4), 12f, 12f, p);
        // Terminal nub
        c.drawRoundRect(new RectF(w - 10, 14, w - 2, h - 14), 4f, 4f, p);

        // Fill
        int fillColor = (pct <= 20 && !charging) ? 0xFFEF4444 : accentColor;
        p.setColor(fillColor);
        float fillW = Math.max(12f, (w - 18) * (pct / 100f));
        c.drawRoundRect(new RectF(5, 7, 5 + fillW, h - 7), 9f, 9f, p);

        // Charging bolt
        if (charging) {
            Paint bolt = new Paint(Paint.ANTI_ALIAS_FLAG);
            bolt.setColor(0xFF0C1210);
            Path path = new Path();
            path.moveTo(56, 9);
            path.lineTo(43, 24);
            path.lineTo(52, 24);
            path.lineTo(48, 36);
            path.lineTo(63, 20);
            path.lineTo(54, 20);
            path.close();
            c.drawPath(path, bolt);
        }
        return bmp;
    }

    private static Bitmap drawStorageDonut(int pct, int accentColor, int trackColor) {
        int size = 100;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(16f);
        p.setStrokeCap(Paint.Cap.ROUND);

        RectF r = new RectF(14, 14, size - 14, size - 14);
        p.setColor(trackColor);
        c.drawArc(r, 0, 360, false, p);

        p.setColor(accentColor);
        c.drawArc(r, -90, Math.max(12f, 3.6f * pct), false, p);
        return bmp;
    }

    private static Bitmap drawRamRing(int pct, int accentColor, int trackColor) {
        int size = 110;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(12f);
        p.setStrokeCap(Paint.Cap.ROUND);

        RectF r = new RectF(14, 14, size - 14, size - 14);
        p.setColor(trackColor);
        c.drawArc(r, 0, 360, false, p);

        p.setColor(accentColor);
        c.drawArc(r, -90, Math.max(12f, 3.6f * pct), false, p);

        // Center subtle pulse dot
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(accentColor);
        c.drawCircle(size / 2f, size / 2f, 10f, dot);
        return bmp;
    }

    private static Bitmap drawWaveChart(float heightFrac, int accentColor) {
        int w = 140, h = 180;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // Clip to rounded tile shape
        Path clip = new Path();
        clip.addRoundRect(new RectF(0, 0, w, h), 28f, 28f, Path.Direction.CW);
        c.clipPath(clip);

        float baseY = h * (1f - heightFrac * 0.58f);
        Path wave = new Path();
        wave.moveTo(0, h);
        wave.lineTo(0, baseY + 12);
        wave.cubicTo(w * 0.30f, baseY - 14, w * 0.65f, baseY + 22, w, baseY - 8);
        wave.lineTo(w, h);
        wave.close();

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        int topColor = (accentColor & 0x00FFFFFF) | 0xCC000000;
        int botColor = (accentColor & 0x00FFFFFF) | 0x33000000;
        fill.setShader(new LinearGradient(0, baseY - 15, 0, h, topColor, botColor, Shader.TileMode.CLAMP));
        c.drawPath(wave, fill);

        // Glowing wave crest line
        Path crest = new Path();
        crest.moveTo(0, baseY + 12);
        crest.cubicTo(w * 0.30f, baseY - 14, w * 0.65f, baseY + 22, w, baseY - 8);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(4f);
        stroke.setColor(accentColor);
        c.drawPath(crest, stroke);

        return bmp;
    }

    private static Bitmap drawWeatherIcon(int code, boolean isDay) {
        int size = 96;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        boolean hasCloud = (code >= 2);
        boolean hasRain = (code >= 51 && code <= 82) || code >= 95;

        // Sun or Moon
        if (code <= 2) {
            p.setColor(isDay ? 0xFFFBBF24 : 0xFFE6C26E);
            float sx = hasCloud ? 62f : 48f;
            float sy = hasCloud ? 34f : 48f;
            c.drawCircle(sx, sy, hasCloud ? 18f : 24f, p);
        }

        // Cloud
        if (hasCloud) {
            p.setColor(0xF2FFFFFF);
            c.drawCircle(36f, 52f, 18f, p);
            c.drawCircle(54f, 46f, 21f, p);
            c.drawCircle(68f, 54f, 14f, p);
            c.drawRoundRect(new RectF(22f, 50f, 76f, 68f), 10f, 10f, p);
        }

        // Rain drops
        if (hasRain) {
            p.setColor(0xFF60A5FA);
            p.setStrokeWidth(5f);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(34f, 74f, 30f, 86f, p);
            c.drawLine(50f, 74f, 46f, 86f, p);
            c.drawLine(66f, 74f, 62f, 86f, p);
        }
        return bmp;
    }
}
