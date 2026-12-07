package com.agus.pulsewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.Locale;

public class PrayerWidgetRenderer {

    private static final int[] BG_IDS = {R.id.bg_p0, R.id.bg_p1, R.id.bg_p2, R.id.bg_p3, R.id.bg_p4};
    private static final int[] LBL_IDS = {R.id.lbl_p0, R.id.lbl_p1, R.id.lbl_p2, R.id.lbl_p3, R.id.lbl_p4};
    private static final int[] VAL_IDS = {R.id.val_p0, R.id.val_p1, R.id.val_p2, R.id.val_p3, R.id.val_p4};

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName comp = new ComponentName(context, PulsePrayerWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(comp);
        if (ids == null || ids.length == 0) return;

        if (!WidgetPrefs.hasLocation(context)) {
            LocationHelper.refreshFromLastKnown(context);
        }

        double lat = WidgetPrefs.getLat(context);
        double lon = WidgetPrefs.getLon(context);
        String city = WidgetPrefs.getCityName(context);
        int style = WidgetPrefs.getStyle(context);

        PrayerTimeCalculator.PrayerTimes pt = PrayerTimeCalculator.calculateForNow(lat, lon);
        RemoteViews views = buildViews(context, pt, city, style);

        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
    }

    private static RemoteViews buildViews(
            Context context, PrayerTimeCalculator.PrayerTimes pt, String city, int style) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_prayer);

        int accent;
        int onAccent;
        int hijriColor;
        int idleMatteColor = 0; // 0 = use translucent glass pill

        if (style == WidgetPrefs.STYLE_MONET) {
            MonetColors m = MonetColors.from(context);
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", m.tileSurface);
            accent = m.accentSoft;
            onAccent = m.onAccent;
            hijriColor = m.accent;
            idleMatteColor = m.trackDark;
        } else if (style == WidgetPrefs.STYLE_NOTHING) {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", 0xFF141414);
            accent = 0xFFD71921;
            onAccent = 0xFFFFFFFF;
            hijriColor = 0xCCFFFFFF;
            idleMatteColor = 0xFF222222;
        } else if (style == WidgetPrefs.STYLE_GLASS) {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card_glass);
            views.setInt(R.id.bg_surface, "setColorFilter", 0);
            accent = 0xFFE6C26E;
            onAccent = 0xFF121814;
            hijriColor = 0xE6E6C26E;
        } else {
            // Unified Material You matching Dashboard & Music
            MonetColors m = MonetColors.materialYou(context);
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", m.tileSurface);
            accent = m.accentSoft;
            onAccent = m.onAccent;
            hijriColor = m.accent;
            idleMatteColor = m.trackDark;
        }

        views.setInt(R.id.ic_crescent, "setColorFilter", accent);
        views.setTextViewText(R.id.txt_city, (city != null ? city : "GPS").toUpperCase(Locale.ROOT));
        views.setTextViewText(R.id.txt_hijri, pt.hijriDate);
        views.setTextColor(R.id.txt_hijri, hijriColor);

        views.setTextViewText(R.id.txt_next_name, pt.names[pt.nextIndex]);
        views.setTextViewText(R.id.txt_countdown, "• " + pt.formatCountdown());
        views.setTextViewText(R.id.txt_next_time, pt.formatTime(pt.nextIndex));
        views.setTextColor(R.id.txt_next_time, accent);

        for (int i = 0; i < 5; i++) {
            boolean isNext = (i == pt.nextIndex);
            views.setTextViewText(LBL_IDS[i], pt.names[i]);
            views.setTextViewText(VAL_IDS[i], pt.formatTime(i));

            if (isNext) {
                views.setImageViewResource(BG_IDS[i], R.drawable.bg_prayer_pill);
                views.setInt(BG_IDS[i], "setColorFilter", accent);
                views.setTextColor(LBL_IDS[i], onAccent);
                views.setTextColor(VAL_IDS[i], onAccent);
            } else if (idleMatteColor != 0) {
                views.setImageViewResource(BG_IDS[i], R.drawable.bg_prayer_pill);
                views.setInt(BG_IDS[i], "setColorFilter", idleMatteColor);
                views.setTextColor(LBL_IDS[i], 0xB8F8F5EC);
                views.setTextColor(VAL_IDS[i], 0xFFF8F5EC);
            } else {
                views.setImageViewResource(BG_IDS[i], R.drawable.bg_prayer_pill_idle);
                views.setInt(BG_IDS[i], "setColorFilter", 0);
                views.setTextColor(LBL_IDS[i], 0xB8F8F5EC);
                views.setTextColor(VAL_IDS[i], 0xFFF8F5EC);
            }
        }

        // Standalone: tap anywhere opens our own Pulse app on the Salah tab
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_SALAH);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context,
                102,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.prayer_widget_root, pi);

        return views;
    }
}
