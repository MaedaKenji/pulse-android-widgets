package com.agus.pulsewidget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class PulseDashboardV2WidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        LocationHelper.refreshFromLastKnown(context);
        DashboardHelper.fetchWeatherIfNeeded(context, false);
        DashboardWidgetRenderer.updateAll(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && intent.getAction() != null) {
            String act = intent.getAction();
            if (Intent.ACTION_TIME_CHANGED.equals(act)
                    || Intent.ACTION_DATE_CHANGED.equals(act)
                    || Intent.ACTION_BOOT_COMPLETED.equals(act)) {
                DashboardWidgetRenderer.updateAll(context);
            }
        }
    }
}
