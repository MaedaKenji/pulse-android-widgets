package com.agus.pulsewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.widget.RemoteViews;

import java.util.Locale;

public class WidgetRenderer {

    public static void updateAllWidgets(Context context, MediaState state) {
        if (state == null) state = MediaState.empty();
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int style = WidgetPrefs.getStyle(context);
        ColorExtractor.PaletteColors colors;
        if (style == WidgetPrefs.STYLE_MONET) {
            MonetColors m = MonetColors.from(context);
            colors = new ColorExtractor.PaletteColors();
            colors.surface = m.tileSurface;
            colors.accent = m.accentSoft;
            colors.onAccent = m.onAccent;
            colors.primaryText = m.textPrimary;
            colors.secondaryText = m.textMuted;
            colors.progressTrack = m.trackDark;
            colors.placeholderBg = m.trackDark;
        } else if (style == WidgetPrefs.STYLE_MATERIAL_YOU) {
            MonetColors m = MonetColors.materialYou(context);
            colors = new ColorExtractor.PaletteColors();
            colors.surface = m.tileSurface;
            colors.accent = m.accentSoft;
            colors.onAccent = m.onAccent;
            colors.primaryText = m.textPrimary;
            colors.secondaryText = m.textMuted;
            colors.progressTrack = m.trackDark;
            colors.placeholderBg = m.trackDark;
        } else {
            colors = ColorExtractor.extractForStyle(state.albumArt, style);
        }

        // Update 4x2 Expanded widgets
        ComponentName expandedComp = new ComponentName(context, PulseExpandedWidgetProvider.class);
        int[] expandedIds = manager.getAppWidgetIds(expandedComp);
        if (expandedIds != null && expandedIds.length > 0) {
            RemoteViews views = buildExpandedViews(context, state, style, colors);
            for (int id : expandedIds) {
                manager.updateAppWidget(id, views);
            }
        }

        // Update 4x1 Compact widgets
        ComponentName compactComp = new ComponentName(context, PulseCompactWidgetProvider.class);
        int[] compactIds = manager.getAppWidgetIds(compactComp);
        if (compactIds != null && compactIds.length > 0) {
            RemoteViews views = buildCompactViews(context, state, style, colors);
            for (int id : compactIds) {
                manager.updateAppWidget(id, views);
            }
        }
    }

    private static RemoteViews buildExpandedViews(
            Context context, MediaState state, int style, ColorExtractor.PaletteColors colors) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_expanded);

        applySurfaceStyle(views, style, colors);

        views.setTextViewText(R.id.txt_source, state.sourceName != null ? state.sourceName.toUpperCase(Locale.ROOT) : "PULSE");
        views.setTextViewText(R.id.txt_title, state.title);
        views.setTextViewText(R.id.txt_artist, state.artist);
        views.setTextColor(R.id.txt_title, colors.primaryText);
        views.setTextColor(R.id.txt_artist, colors.secondaryText);
        views.setTextColor(R.id.txt_elapsed, colors.secondaryText);
        views.setTextColor(R.id.txt_duration, colors.secondaryText);

        // Album art (circular for Nothing OS, rounded squircle for Material You & Glass)
        boolean circular = (style == WidgetPrefs.STYLE_NOTHING);
        Bitmap artBitmap = createStyledArtBitmap(state.albumArt, 200, circular ? 100f : 38f, colors.placeholderBg, colors.accent);
        views.setImageViewBitmap(R.id.img_album_art, artBitmap);

        // Progress bar
        long pos = state.getCurrentPositionMs();
        long dur = state.durationMs;
        float fraction = (dur > 0) ? Math.min(1f, Math.max(0f, (float) pos / (float) dur)) : 0f;
        views.setTextViewText(R.id.txt_elapsed, formatTime(pos));
        views.setTextViewText(R.id.txt_duration, formatTime(dur));
        Bitmap progressBitmap = createProgressBitmap(360, 14, fraction, colors.progressTrack, colors.accent);
        views.setImageViewBitmap(R.id.img_progress, progressBitmap);

        // Controls
        applyControls(context, views, state, colors);

        return views;
    }

    private static RemoteViews buildCompactViews(
            Context context, MediaState state, int style, ColorExtractor.PaletteColors colors) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_compact);

        applySurfaceStyle(views, style, colors);

        views.setTextViewText(R.id.txt_title, state.title);
        views.setTextViewText(R.id.txt_artist, state.artist);
        views.setTextColor(R.id.txt_title, colors.primaryText);
        views.setTextColor(R.id.txt_artist, colors.secondaryText);

        boolean circular = (style == WidgetPrefs.STYLE_NOTHING);
        Bitmap artBitmap = createStyledArtBitmap(state.albumArt, 140, circular ? 70f : 28f, colors.placeholderBg, colors.accent);
        views.setImageViewBitmap(R.id.img_album_art, artBitmap);

        applyControls(context, views, state, colors);

        return views;
    }

    private static void applySurfaceStyle(RemoteViews views, int style, ColorExtractor.PaletteColors colors) {
        if (style == WidgetPrefs.STYLE_GLASS) {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card_glass);
            views.setInt(R.id.bg_surface, "setColorFilter", 0);
        } else {
            views.setImageViewResource(R.id.bg_surface, R.drawable.bg_card);
            views.setInt(R.id.bg_surface, "setColorFilter", colors.surface);
        }
    }

    private static void applyControls(
            Context context, RemoteViews views, MediaState state, ColorExtractor.PaletteColors colors) {
        views.setInt(R.id.bg_play_pause, "setColorFilter", colors.accent);
        views.setImageViewResource(R.id.btn_play_pause, state.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        views.setInt(R.id.btn_play_pause, "setColorFilter", colors.onAccent);
        views.setInt(R.id.btn_prev, "setColorFilter", colors.primaryText);
        views.setInt(R.id.btn_next, "setColorFilter", colors.primaryText);

        views.setOnClickPendingIntent(R.id.btn_play_pause_wrap, actionIntent(context, MediaControlReceiver.ACTION_PLAY_PAUSE, 1));
        views.setOnClickPendingIntent(R.id.btn_next, actionIntent(context, MediaControlReceiver.ACTION_NEXT, 2));
        views.setOnClickPendingIntent(R.id.btn_prev, actionIntent(context, MediaControlReceiver.ACTION_PREV, 3));
        views.setOnClickPendingIntent(R.id.img_album_art, actionIntent(context, MediaControlReceiver.ACTION_OPEN_APP, 4));
        views.setOnClickPendingIntent(R.id.top_info_row, actionIntent(context, MediaControlReceiver.ACTION_OPEN_APP, 5));
    }

    private static PendingIntent actionIntent(Context context, String action, int requestCode) {
        Intent intent = new Intent(context, MediaControlReceiver.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static Bitmap createStyledArtBitmap(Bitmap src, int size, float radius, int bgColor, int accentColor) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF rectF = new RectF(0, 0, size, size);

        if (src != null && !src.isRecycled()) {
            // Center-crop square
            int w = src.getWidth();
            int h = src.getHeight();
            int crop = Math.min(w, h);
            int x = (w - crop) / 2;
            int y = (h - crop) / 2;
            Rect srcRect = new Rect(x, y, x + crop, y + crop);

            canvas.drawRoundRect(rectF, radius, radius, paint);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            canvas.drawBitmap(src, srcRect, new Rect(0, 0, size, size), paint);
        } else {
            // Sleek vinyl / music placeholder
            paint.setColor(bgColor);
            canvas.drawRoundRect(rectF, radius, radius, paint);

            Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(size * 0.04f);
            ringPaint.setColor(0x33FFFFFF);
            canvas.drawCircle(size / 2f, size / 2f, size * 0.28f, ringPaint);

            Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            dotPaint.setColor(accentColor);
            canvas.drawCircle(size / 2f, size / 2f, size * 0.11f, dotPaint);
        }
        return output;
    }

    private static Bitmap createProgressBitmap(int width, int height, float fraction, int trackColor, int fillColor) {
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = height / 2f;

        paint.setColor(trackColor);
        canvas.drawRoundRect(new RectF(0, 0, width, height), r, r, paint);

        if (fraction > 0.005f) {
            float fillW = Math.max(height, width * fraction);
            paint.setColor(fillColor);
            canvas.drawRoundRect(new RectF(0, 0, fillW, height), r, r, paint);
        }
        return bmp;
    }

    private static String formatTime(long ms) {
        if (ms <= 0) return "0:00";
        long totalSec = ms / 1000;
        long min = totalSec / 60;
        long sec = totalSec % 60;
        return String.format(Locale.ROOT, "%d:%02d", min, sec);
    }
}
