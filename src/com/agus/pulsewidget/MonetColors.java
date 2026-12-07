package com.agus.pulsewidget;

import android.content.Context;
import android.os.Build;

/**
 * Unified color tokens so Dashboard V1, Dashboard V2, Salah, and Music
 * all share 100% consistent coloring within each theme.
 */
public class MonetColors {
    public int outerSurface;   // Deep background / container
    public int tileSurface;    // Card / tile surface
    public int trackDark;      // Inactive pill / gauge track (matte, no white haze)
    public int accent;         // Secondary / muted accent (labels, weekday, Hijri)
    public int accentSoft;     // Primary highlight accent (active prayer, play FAB, ring)
    public int onAccent;       // Text/icon on accent
    public int textPrimary;    // Crisp white / off-white
    public int textMuted;      // Secondary text

    /** Pure Matte Dark (#171717) + Warm Wallpaper Taupe (matches HyperOS 2x2 dark style) */
    public static MonetColors from(Context context) {
        MonetColors m = new MonetColors();
        m.outerSurface = 0xFF0E0E0E;
        m.tileSurface = 0xFF171717;
        m.trackDark = 0xFF262523;
        m.accent = 0xFF9A8E7E;
        m.accentSoft = 0xFFB8AC9B;
        m.onAccent = 0xFF121212;
        m.textPrimary = 0xFFFFFFFF;
        m.textMuted = 0xFF9A8E7E;

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                int sysAccent = context.getColor(android.R.color.system_accent2_400);
                int sysSoft = context.getColor(android.R.color.system_accent2_300);
                m.accent = sysAccent;
                m.accentSoft = sysSoft;
                m.textMuted = sysAccent;
                m.onAccent = ColorExtractor.isLightColor(m.accentSoft) ? 0xFF121212 : 0xFFFFFFFF;
            } catch (Exception ignored) {
            }
        }
        return m;
    }

    /** Unified Material You (Android 12+ system_accent1 / system_neutral1 across ALL widgets) */
    public static MonetColors materialYou(Context context) {
        MonetColors m = new MonetColors();
        m.outerSurface = 0xFF111418;
        m.tileSurface = 0xFF1B2028;
        m.trackDark = 0xFF28303B;
        m.accent = 0xFF93B4E8;
        m.accentSoft = 0xFFA8C7FA;
        m.onAccent = 0xFF0B192C;
        m.textPrimary = 0xFFF5F7FA;
        m.textMuted = 0xFFA6B4C8;

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                int n900 = context.getColor(android.R.color.system_neutral1_900);
                int n800 = context.getColor(android.R.color.system_neutral1_800);
                int a1_200 = context.getColor(android.R.color.system_accent1_200);
                int a1_300 = context.getColor(android.R.color.system_accent1_300);
                m.outerSurface = blend(n900, 0xFF0A0A0A, 0.35f);
                m.tileSurface = n900;
                m.trackDark = blend(n900, n800, 0.55f);
                m.accent = a1_300;
                m.accentSoft = a1_200;
                m.onAccent = ColorExtractor.isLightColor(a1_200) ? 0xFF121212 : 0xFFFFFFFF;
                m.textPrimary = context.getColor(android.R.color.system_neutral1_50);
                m.textMuted = context.getColor(android.R.color.system_neutral2_300);
            } catch (Exception ignored) {
            }
        }
        return m;
    }

    private static int blend(int c1, int c2, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(((c1 >> 16) & 0xFF) * inv + ((c2 >> 16) & 0xFF) * ratio);
        int g = Math.round(((c1 >> 8) & 0xFF) * inv + ((c2 >> 8) & 0xFF) * ratio);
        int b = Math.round((c1 & 0xFF) * inv + (c2 & 0xFF) * ratio);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
