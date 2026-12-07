package com.agus.pulsewidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class MediaControlReceiver extends BroadcastReceiver {
    public static final String ACTION_PLAY_PAUSE = "com.agus.pulsewidget.ACTION_PLAY_PAUSE";
    public static final String ACTION_NEXT = "com.agus.pulsewidget.ACTION_NEXT";
    public static final String ACTION_PREV = "com.agus.pulsewidget.ACTION_PREV";
    public static final String ACTION_OPEN_APP = "com.agus.pulsewidget.ACTION_OPEN_APP";
    public static final String ACTION_WIDGET_PINNED = "com.agus.pulsewidget.ACTION_WIDGET_PINNED";
    public static final String ACTION_REFRESH_DASHBOARD = "com.agus.pulsewidget.ACTION_REFRESH_DASHBOARD";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (ACTION_WIDGET_PINNED.equals(action)) {
            MediaListenerService.refreshNow(context);
            return;
        }
        if (ACTION_REFRESH_DASHBOARD.equals(action)) {
            LocationHelper.refreshFromLastKnown(context);
            DashboardHelper.fetchWeatherIfNeeded(context, true);
            DashboardWidgetRenderer.updateAll(context);
            Toast.makeText(context, "Refreshing Dashboard & GPS Weather...", Toast.LENGTH_SHORT).show();
            return;
        }
        MediaListenerService.dispatchAction(context, action);
    }
}
