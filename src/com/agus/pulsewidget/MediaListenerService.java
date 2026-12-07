package com.agus.pulsewidget;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.view.KeyEvent;

import java.util.List;

public class MediaListenerService extends NotificationListenerService {

    private static volatile MediaListenerService instance;
    private static volatile MediaState cachedState = MediaState.empty();

    private MediaSessionManager sessionManager;
    private MediaController activeController;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean tickerRunning = false;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            this::updateActiveController;

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            extractAndRender();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            extractAndRender();
        }

        @Override
        public void onSessionDestroyed() {
            refreshSessions();
        }
    };

    private final Runnable progressTicker = new Runnable() {
        @Override
        public void run() {
            if (!tickerRunning) return;
            MediaState st = cachedState;
            if (st != null && st.isPlaying && isScreenOn()) {
                WidgetRenderer.updateAllWidgets(MediaListenerService.this, st);
                handler.postDelayed(this, 2000);
            } else {
                tickerRunning = false;
            }
        }
    };

    private final Runnable prayerTicker = new Runnable() {
        @Override
        public void run() {
            if (instance != MediaListenerService.this) return;
            if (isScreenOn()) {
                PrayerWidgetRenderer.updateAll(MediaListenerService.this);
                DashboardWidgetRenderer.updateAll(MediaListenerService.this);
            }
            handler.postDelayed(this, 15000);
        }
    };

    public static MediaState getCachedState() {
        return cachedState != null ? cachedState : MediaState.empty();
    }

    public static boolean isServiceConnected() {
        return instance != null;
    }

    public static void refreshNow(Context context) {
        MediaListenerService svc = instance;
        if (svc != null) {
            svc.refreshSessions();
        } else {
            WidgetRenderer.updateAllWidgets(context, getCachedState());
        }
        PrayerWidgetRenderer.updateAll(context);
        DashboardWidgetRenderer.updateAll(context);
    }

    public static void dispatchAction(Context context, String action) {
        MediaListenerService svc = instance;
        MediaController ctrl = (svc != null) ? svc.activeController : null;

        if (MediaControlReceiver.ACTION_OPEN_APP.equals(action)) {
            if (ctrl != null) {
                try {
                    PendingIntent pi = ctrl.getSessionActivity();
                    if (pi != null) {
                        pi.send();
                        return;
                    }
                } catch (Exception ignored) {
                }
                String pkg = ctrl.getPackageName();
                if (pkg != null) {
                    Intent launch = context.getPackageManager().getLaunchIntentForPackage(pkg);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(launch);
                        return;
                    }
                }
            }
            // Fallback: open companion app
            Intent main = new Intent(context, MainActivity.class);
            main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(main);
            return;
        }

        if (ctrl != null) {
            MediaController.TransportControls tc = ctrl.getTransportControls();
            if (MediaControlReceiver.ACTION_PLAY_PAUSE.equals(action)) {
                PlaybackState ps = ctrl.getPlaybackState();
                boolean playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
                if (playing) {
                    tc.pause();
                } else {
                    tc.play();
                }
                return;
            } else if (MediaControlReceiver.ACTION_NEXT.equals(action)) {
                tc.skipToNext();
                return;
            } else if (MediaControlReceiver.ACTION_PREV.equals(action)) {
                tc.skipToPrevious();
                return;
            }
        }

        // Fallback via AudioManager media key event (resumes last player if no active session)
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            int keyCode = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
            if (MediaControlReceiver.ACTION_NEXT.equals(action)) {
                keyCode = KeyEvent.KEYCODE_MEDIA_NEXT;
            } else if (MediaControlReceiver.ACTION_PREV.equals(action)) {
                keyCode = KeyEvent.KEYCODE_MEDIA_PREVIOUS;
            }
            long now = SystemClock.uptimeMillis();
            am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        sessionManager = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
        if (sessionManager != null) {
            ComponentName cn = new ComponentName(this, MediaListenerService.class);
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, cn);
                refreshSessions();
            } catch (SecurityException ignored) {
            }
        }
        handler.removeCallbacks(prayerTicker);
        handler.postDelayed(prayerTicker, 5000);
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        cleanup();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cleanup();
    }

    private void cleanup() {
        stopTicker();
        handler.removeCallbacks(prayerTicker);
        if (activeController != null) {
            try {
                activeController.unregisterCallback(controllerCallback);
            } catch (Exception ignored) {
            }
            activeController = null;
        }
        if (sessionManager != null) {
            try {
                sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
            } catch (Exception ignored) {
            }
        }
        if (instance == this) {
            instance = null;
        }
    }

    private void refreshSessions() {
        if (sessionManager == null) return;
        try {
            ComponentName cn = new ComponentName(this, MediaListenerService.class);
            List<MediaController> controllers = sessionManager.getActiveSessions(cn);
            updateActiveController(controllers);
        } catch (SecurityException ignored) {
        }
    }

    private void updateActiveController(List<MediaController> controllers) {
        MediaController chosen = null;
        if (controllers != null && !controllers.isEmpty()) {
            // Prefer currently playing controller
            for (MediaController c : controllers) {
                PlaybackState ps = c.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                    chosen = c;
                    break;
                }
            }
            if (chosen == null) {
                chosen = controllers.get(0);
            }
        }

        if (activeController != chosen) {
            if (activeController != null) {
                try {
                    activeController.unregisterCallback(controllerCallback);
                } catch (Exception ignored) {
                }
            }
            activeController = chosen;
            if (activeController != null) {
                activeController.registerCallback(controllerCallback, handler);
            }
        }

        extractAndRender();
    }

    private void extractAndRender() {
        MediaController ctrl = activeController;
        if (ctrl == null) {
            cachedState = MediaState.empty();
            stopTicker();
            WidgetRenderer.updateAllWidgets(this, cachedState);
            return;
        }

        MediaState st = new MediaState();
        st.packageName = ctrl.getPackageName();
        st.sourceName = resolveAppName(st.packageName);

        MediaMetadata meta = ctrl.getMetadata();
        if (meta != null) {
            String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
            if (title == null || title.trim().isEmpty()) {
                title = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            }
            String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (artist == null || artist.trim().isEmpty()) {
                artist = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
            }
            if (artist == null || artist.trim().isEmpty()) {
                artist = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            }

            if (title != null && !title.trim().isEmpty()) st.title = title;
            if (artist != null && !artist.trim().isEmpty()) st.artist = artist;
            st.durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);

            Bitmap art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            st.albumArt = art;
        }

        PlaybackState ps = ctrl.getPlaybackState();
        if (ps != null) {
            st.isPlaying = (ps.getState() == PlaybackState.STATE_PLAYING);
            st.positionMs = ps.getPosition();
            st.stateUpdateTimeMs = ps.getLastPositionUpdateTime();
            st.playbackSpeed = ps.getPlaybackSpeed();
        }

        cachedState = st;
        WidgetRenderer.updateAllWidgets(this, st);

        if (st.isPlaying) {
            startTicker();
        } else {
            stopTicker();
        }
    }

    private void startTicker() {
        if (!tickerRunning) {
            tickerRunning = true;
            handler.removeCallbacks(progressTicker);
            handler.postDelayed(progressTicker, 2000);
        }
    }

    private void stopTicker() {
        tickerRunning = false;
        handler.removeCallbacks(progressTicker);
    }

    private boolean isScreenOn() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isInteractive();
    }

    private String resolveAppName(String pkg) {
        if (pkg == null) return "PULSE";
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(info);
            if (label != null && label.length() > 0) {
                return label.toString();
            }
        } catch (Exception ignored) {
        }
        return "MEDIA";
    }
}
