package com.agus.pulsewidget;

import android.graphics.Bitmap;
import android.graphics.Color;

public class ColorExtractor {

    public static class PaletteColors {
        public int surface;
        public int accent;
        public int onAccent;
        public int primaryText;
        public int secondaryText;
        public int progressTrack;
        public int placeholderBg;

        public static PaletteColors defaultMaterialYou() {
            PaletteColors p = new PaletteColors();
            p.surface = 0xFF1A1E28;
            p.accent = 0xFF7CA7FF;
            p.onAccent = 0xFF0A1429;
            p.primaryText = 0xFFF5F7FA;
            p.secondaryText = 0xB8E2E8F5;
            p.progressTrack = 0x3DFFFFFF;
            p.placeholderBg = 0xFF282E3D;
            return p;
        }

        public static PaletteColors nothingStyle() {
            PaletteColors p = new PaletteColors();
            p.surface = 0xFF111111;
            p.accent = 0xFFD71921;
            p.onAccent = 0xFFFFFFFF;
            p.primaryText = 0xFFFFFFFF;
            p.secondaryText = 0xB3E0E0E0;
            p.progressTrack = 0x38FFFFFF;
            p.placeholderBg = 0xFF222222;
            return p;
        }

        public static PaletteColors glassStyle(int accentColor) {
            PaletteColors p = new PaletteColors();
            p.surface = 0x00000000; // uses bg_card_glass drawable
            p.accent = accentColor;
            p.onAccent = isLightColor(accentColor) ? 0xFF101318 : 0xFFFFFFFF;
            p.primaryText = 0xFFFFFFFF;
            p.secondaryText = 0xB8E8ECF4;
            p.progressTrack = 0x40FFFFFF;
            p.placeholderBg = 0x33FFFFFF;
            return p;
        }
    }

    public static PaletteColors extractForStyle(Bitmap bitmap, int style) {
        if (style == WidgetPrefs.STYLE_NOTHING) {
            return PaletteColors.nothingStyle();
        }

        PaletteColors dynamic = extractDynamic(bitmap);
        if (style == WidgetPrefs.STYLE_GLASS) {
            return PaletteColors.glassStyle(dynamic.accent);
        }
        return dynamic;
    }

    public static PaletteColors extractDynamic(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return PaletteColors.defaultMaterialYou();
        }

        Bitmap small = Bitmap.createScaledBitmap(bitmap, 24, 24, true);
        int width = small.getWidth();
        int height = small.getHeight();

        // Hue histogram (24 buckets of 15 deg each)
        float[] bucketScore = new float[24];
        float[] bucketR = new float[24];
        float[] bucketG = new float[24];
        float[] bucketB = new float[24];
        float[] bucketCount = new float[24];

        long sumR = 0, sumG = 0, sumB = 0;
        int totalPixels = 0;
        float[] hsv = new float[3];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = small.getPixel(x, y);
                int a = Color.alpha(pixel);
                if (a < 128) continue;

                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                sumR += r;
                sumG += g;
                sumB += b;
                totalPixels++;

                Color.RGBToHSV(r, g, b, hsv);
                float sat = hsv[1];
                float val = hsv[2];

                // Favor vibrant mid-bright colors for accent
                if (sat > 0.22f && val > 0.22f && val < 0.96f) {
                    int bucket = ((int) (hsv[0] / 15f)) % 24;
                    float weight = sat * sat * (0.5f + val);
                    bucketScore[bucket] += weight;
                    bucketR[bucket] += r * weight;
                    bucketG[bucket] += g * weight;
                    bucketB[bucket] += b * weight;
                    bucketCount[bucket] += weight;
                }
            }
        }

        if (small != bitmap) {
            small.recycle();
        }

        if (totalPixels == 0) {
            return PaletteColors.defaultMaterialYou();
        }

        int bestBucket = -1;
        float bestScore = 0f;
        for (int i = 0; i < 24; i++) {
            if (bucketScore[i] > bestScore) {
                bestScore = bucketScore[i];
                bestBucket = i;
            }
        }

        int baseColor;
        if (bestBucket >= 0 && bucketCount[bestBucket] > 0f) {
            int r = clamp((int) (bucketR[bestBucket] / bucketCount[bestBucket]));
            int g = clamp((int) (bucketG[bestBucket] / bucketCount[bestBucket]));
            int b = clamp((int) (bucketB[bestBucket] / bucketCount[bestBucket]));
            baseColor = Color.rgb(r, g, b);
        } else {
            int r = clamp((int) (sumR / totalPixels));
            int g = clamp((int) (sumG / totalPixels));
            int b = clamp((int) (sumB / totalPixels));
            baseColor = Color.rgb(r, g, b);
        }

        float[] baseHsv = new float[3];
        Color.colorToHSV(baseColor, baseHsv);

        // Rich dark Material You tonal surface
        float[] surfaceHsv = new float[] {
                baseHsv[0],
                Math.min(0.42f, Math.max(0.14f, baseHsv[1] * 0.65f)),
                0.18f
        };
        int surfaceColor = Color.HSVToColor(0xF2, surfaceHsv);

        // Placeholder container slightly lighter than surface
        float[] placeholderHsv = new float[] {
                baseHsv[0],
                Math.min(0.36f, baseHsv[1] * 0.55f),
                0.28f
        };
        int placeholderBg = Color.HSVToColor(0xFF, placeholderHsv);

        // Bright expressive Material 3 accent pill button
        float[] accentHsv = new float[] {
                baseHsv[0],
                Math.min(0.72f, Math.max(0.32f, baseHsv[1] * 0.9f)),
                0.92f
        };
        int accentColor = Color.HSVToColor(0xFF, accentHsv);

        PaletteColors p = new PaletteColors();
        p.surface = surfaceColor;
        p.accent = accentColor;
        p.onAccent = isLightColor(accentColor) ? 0xFF101318 : 0xFFFFFFFF;
        p.primaryText = 0xFFF7F8FA;
        p.secondaryText = 0xBFE6E9F0;
        p.progressTrack = 0x3DFFFFFF;
        p.placeholderBg = placeholderBg;
        return p;
    }

    public static boolean isLightColor(int color) {
        double luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return luminance > 0.58;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
