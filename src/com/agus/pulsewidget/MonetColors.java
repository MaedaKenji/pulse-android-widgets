package com.agus.pulsewidget;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;

/**
 * Extracts live colors directly from the user's actual Home Screen wallpaper
 * via WallpaperManager.getWallpaperColors(FLAG_SYSTEM) (works reliably on HyperOS/MIUI
 * where system_accent1 often ignores wallpaper colors).
 */
public class MonetColors {
    public int outerSurface;   // Deep background / container
    public int tileSurface;    // Card / tile surface
    public int trackDark;      // Inactive pill / gauge track (matte, no white haze)
    public int accent;         // Secondary / muted wallpaper accent (labels, weekday, Hijri)
    public int accentSoft;     // Primary wallpaper highlight (active prayer, play FAB, ring)
    public int onAccent;       // Text/icon on accent
    public int textPrimary;    // Crisp white / off-white
    public int textMuted;      // Secondary text

    /**
     * Pure Matte Dark (#171717) + True Live Wallpaper Accent Palette
     */
    public static MonetColors from(Context context) {
        float[] seedHsv = extractWallpaperHueSat(context);
        float hue = seedHsv[0];
        float sat = seedHsv[1];

        MonetColors m = new MonetColors();
        // Pure matte dark surfaces subtly harmonized to wallpaper hue (zero white haze)
        m.outerSurface = Color.HSVToColor(0xFF, new float[]{hue, Math.min(0.10f, sat * 0.25f), 0.06f});
        m.tileSurface = Color.HSVToColor(0xFF, new float[]{hue, Math.min(0.12f, sat * 0.30f), 0.10f});
        m.trackDark = Color.HSVToColor(0xFF, new float[]{hue, Math.min(0.14f, sat * 0.35f), 0.17f});

        // True wallpaper accent tones (muted warm taupe/bronze on dark gold wallpaper, etc.)
        m.accent = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.65f, 0.14f, 0.42f), 0.65f});
        m.accentSoft = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.72f, 0.18f, 0.50f), 0.78f});
        m.onAccent = ColorExtractor.isLightColor(m.accentSoft) ? 0xFF121212 : 0xFFFFFFFF;
        m.textPrimary = 0xFFFFFFFF;
        m.textMuted = m.accent;
        return m;
    }

    /**
     * Richer Material You Tonal Palette derived directly from the live wallpaper
     */
    public static MonetColors materialYou(Context context) {
        float[] seedHsv = extractWallpaperHueSat(context);
        float hue = seedHsv[0];
        float sat = seedHsv[1];

        MonetColors m = new MonetColors();
        m.outerSurface = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.40f, 0.12f, 0.32f), 0.09f});
        m.tileSurface = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.45f, 0.15f, 0.36f), 0.14f});
        m.trackDark = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.45f, 0.15f, 0.35f), 0.22f});
        m.accent = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.80f, 0.24f, 0.58f), 0.74f});
        m.accentSoft = Color.HSVToColor(0xFF, new float[]{hue, clamp(sat * 0.85f, 0.28f, 0.65f), 0.88f});
        m.onAccent = ColorExtractor.isLightColor(m.accentSoft) ? 0xFF141210 : 0xFFFFFFFF;
        m.textPrimary = 0xFFFAF8F5;
        m.textMuted = m.accent;
        return m;
    }

    private static float[] extractWallpaperHueSat(Context context) {
        // Default warm bronze/taupe fallback
        float[] bestHsv = new float[]{36f, 0.28f, 0.60f};
        try {
            WallpaperManager wm = WallpaperManager.getInstance(context);
            if (wm != null) {
                WallpaperColors wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                if (wc != null) {
                    Color[] candidates = new Color[]{
                            wc.getPrimaryColor(),
                            wc.getSecondaryColor(),
                            wc.getTertiaryColor()
                    };
                    float bestScore = -1f;
                    float[] hsv = new float[3];
                    for (Color c : candidates) {
                        if (c == null) continue;
                        int argb = c.toArgb();
                        Color.colorToHSV(argb, hsv);
                        // Prefer the most chromatic (non-grey) wallpaper color
                        float score = hsv[1] * (0.4f + 0.6f * hsv[2]);
                        if (score > bestScore && hsv[1] > 0.05f) {
                            bestScore = score;
                            bestHsv[0] = hsv[0];
                            bestHsv[1] = hsv[1];
                            bestHsv[2] = hsv[2];
                        }
                    }
                    if (bestScore >= 0f) {
                        return bestHsv;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // Secondary fallback: Android 12+ system Monet token
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                int sys = context.getColor(android.R.color.system_accent1_400);
                Color.colorToHSV(sys, bestHsv);
            } catch (Exception ignored) {
            }
        }
        return bestHsv;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
