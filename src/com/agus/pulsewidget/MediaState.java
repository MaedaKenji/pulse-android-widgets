package com.agus.pulsewidget;

import android.graphics.Bitmap;

public class MediaState {
    public String title = "Not Playing";
    public String artist = "Tap play to start music";
    public String sourceName = "PULSE";
    public String packageName = null;
    public Bitmap albumArt = null;
    public boolean isPlaying = false;
    public long positionMs = 0;
    public long durationMs = 0;
    public long stateUpdateTimeMs = 0;
    public float playbackSpeed = 1.0f;

    public long getCurrentPositionMs() {
        if (durationMs <= 0) return 0;
        long pos = positionMs;
        if (isPlaying && stateUpdateTimeMs > 0) {
            long elapsed = android.os.SystemClock.elapsedRealtime() - stateUpdateTimeMs;
            if (elapsed > 0) {
                pos += (long) (elapsed * (playbackSpeed > 0 ? playbackSpeed : 1.0f));
            }
        }
        if (pos < 0) pos = 0;
        if (pos > durationMs) pos = durationMs;
        return pos;
    }

    public static MediaState empty() {
        return new MediaState();
    }
}
