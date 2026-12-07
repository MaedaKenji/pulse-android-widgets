package com.agus.pulsewidget;

import android.content.Context;
import android.os.Build;

/**
 * Pure matte dark charcoal (#171717) with subtle warm wallpaper-synced accent
 * — zero whitish haze, zero translucent grey wash.
 */
public class MonetColors {
    public int outerSurface;   // Pure deep black-charcoal (#0E0E0E)
    public int tileSurface;    // Pure matte dark card (#171717)
    public int trackDark;      // Dark matte gauge track (#2C2B29)
    public int accent;         // Warm taupe/wallpaper accent (#9A8E7E)
    public int accentSoft;     // Clean warm sand (#B8AC9B)
    public int onAccent;       // Text/icon on accent (#121212)
    public int textPrimary;    // Pure white (#FFFFFF)
    public int textMuted;      // Warm muted taupe (#9A8E7E)

    public static MonetColors from(Context context) {
        MonetColors m = new MonetColors();
        m.outerSurface = 0xFF0E0E0E;
        m.tileSurface = 0xFF171717;
        m.trackDark = 0xFF2C2B29;
        m.accent = 0xFF9A8E7E;
        m.accentSoft = 0xFFB8AC9B;
        m.onAccent = 0xFF121212;
        m.textPrimary = 0xFFFFFFFF;
        m.textMuted = 0xFF9A8E7E;

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                // Only pull the subtle hue accent from system Monet; keep surfaces pure matte dark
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
}
