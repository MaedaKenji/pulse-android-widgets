package com.agus.pulsewidget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 2001;
    public static final String EXTRA_TAB = "pulse_tab";
    public static final int TAB_DASHBOARD = 0;
    public static final int TAB_SALAH = 1;
    public static final int TAB_MUSIC = 2;
    public static final int TAB_STYLE = 3;

    private int currentTab = TAB_DASHBOARD;

    private TextView headerTitle;
    private TextView headerSubtitle;
    private LinearLayout contentContainer;
    private final LinearLayout[] navItems = new LinearLayout[4];
    private final TextView[] navIcons = new TextView[4];
    private final TextView[] navLabels = new TextView[4];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(0xFF0C1014);

        // Top Header Bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(46), dp(20), dp(14));
        header.setBackgroundColor(0xFF0C1014);

        headerTitle = new TextView(this);
        headerTitle.setTextColor(0xFFF8F9FA);
        headerTitle.setTextSize(24);
        headerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(headerTitle);

        headerSubtitle = new TextView(this);
        headerSubtitle.setTextColor(0xFF8E9AA8);
        headerSubtitle.setTextSize(13);
        headerSubtitle.setPadding(0, dp(2), 0, 0);
        header.addView(headerSubtitle);

        shell.addView(header);

        // Main Scrollable Tab Body
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        scroll.setLayoutParams(scrollLp);

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(18), dp(6), dp(18), dp(24));
        scroll.addView(contentContainer);
        shell.addView(scroll);

        // Divider above bottom nav
        View divider = new View(this);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        divider.setBackgroundColor(0xFF1C232B);
        shell.addView(divider);

        // Bottom Navigation Bar
        LinearLayout bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setBackgroundColor(0xFF10151B);
        bottomNav.setPadding(dp(8), dp(8), dp(8), dp(14));

        String[] icons = {"⊞", "☾", "♫", "✦"};
        String[] labels = {"Dashboard", "Salah", "Music", "Style"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4), dp(8), dp(4), dp(8));
            item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            item.setOnClickListener(v -> selectTab(idx));

            TextView ic = new TextView(this);
            ic.setText(icons[i]);
            ic.setTextSize(17);
            ic.setGravity(Gravity.CENTER);
            item.addView(ic);

            TextView lb = new TextView(this);
            lb.setText(labels[i]);
            lb.setTextSize(11);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(2), 0, 0);
            item.addView(lb);

            navItems[i] = item;
            navIcons[i] = ic;
            navLabels[i] = lb;
            bottomNav.addView(item);
        }
        shell.addView(bottomNav);

        setContentView(shell);
        int startTab = getIntent() != null ? getIntent().getIntExtra(EXTRA_TAB, TAB_DASHBOARD) : TAB_DASHBOARD;
        selectTab(startTab);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.hasExtra(EXTRA_TAB)) {
            selectTab(intent.getIntExtra(EXTRA_TAB, TAB_DASHBOARD));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (LocationHelper.hasLocationPermission(this)) {
            LocationHelper.refreshFromLastKnown(this);
        }
        MediaListenerService.refreshNow(this);
        renderCurrentTab();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION && LocationHelper.hasLocationPermission(this)) {
            LocationHelper.requestFreshLocation(this, () -> runOnUiThread(() -> {
                PrayerWidgetRenderer.updateAll(this);
                DashboardWidgetRenderer.updateAll(this);
                renderCurrentTab();
            }));
        }
    }

    private void selectTab(int tab) {
        currentTab = tab;
        updateBottomNavStyles();
        renderCurrentTab();
    }

    private void updateBottomNavStyles() {
        int[] accents = {0xFF60A5FA, 0xFFE6C26E, 0xFF7CA7FF, 0xFF5EEAD4};
        for (int i = 0; i < 4; i++) {
            boolean active = (i == currentTab);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(14));
            bg.setColor(active ? 0xFF1B242E : Color.TRANSPARENT);
            navItems[i].setBackground(bg);

            int color = active ? accents[i] : 0xFF7A8694;
            navIcons[i].setTextColor(color);
            navLabels[i].setTextColor(active ? Color.WHITE : 0xFF7A8694);
            navLabels[i].setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void renderCurrentTab() {
        contentContainer.removeAllViews();
        switch (currentTab) {
            case TAB_DASHBOARD:
                headerTitle.setText("Bento Dashboard");
                headerSubtitle.setText("GPS weather, live telemetry, clock & battery");
                buildDashboardTab();
                break;
            case TAB_SALAH:
                headerTitle.setText("Salah Times");
                headerSubtitle.setText("Standalone GPS Kemenag RI prayer schedule");
                buildSalahTab();
                break;
            case TAB_MUSIC:
                headerTitle.setText("Music Controller");
                headerSubtitle.setText("Universal widget for Spotify & local players");
                buildMusicTab();
                break;
            case TAB_STYLE:
                headerTitle.setText("Style & Settings");
                headerSubtitle.setText("Customize widget theme & manage permissions");
                buildStyleTab();
                break;
        }
    }

    // ==================== TAB 1: DASHBOARD ====================
    private void buildDashboardTab() {
        DashboardHelper.fetchWeatherIfNeeded(this, false);
        DashboardHelper.Telemetry t = DashboardHelper.readTelemetry(this);
        int tempC = WidgetPrefs.getWeatherTemp(this);
        int wCode = WidgetPrefs.getWeatherCode(this);
        String city = WidgetPrefs.getCityName(this);

        // Live Preview Card
        LinearLayout card = makeCard(0xFF141C26, 0x3360A5FA);
        TextView top = new TextView(this);
        top.setText(tempC + "°C  •  " + DashboardHelper.weatherCodeToLabel(wCode));
        top.setTextColor(Color.WHITE);
        top.setTextSize(20);
        top.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(top);

        TextView loc = new TextView(this);
        loc.setText("GPS: " + city);
        loc.setTextColor(0xFF93C5FD);
        loc.setTextSize(12);
        loc.setPadding(0, dp(3), 0, dp(14));
        card.addView(loc);

        // Telemetry 4-pill strip
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(makeMetricPill("Battery", t.batteryPct + (t.isCharging ? "% ⚡" : "%"), 0xFF4ADE80, false));
        row.addView(makeMetricPill("Storage", t.storageUsedPct + "%", 0xFF60A5FA, true));
        row.addView(makeMetricPill("RAM", t.ramUsedPct + "%", 0xFFA78BFA, true));
        row.addView(makeMetricPill("Temp", String.format(Locale.ROOT, "%.0f°C", t.batteryTempC), 0xFFFBBF24, true));
        card.addView(row);
        contentContainer.addView(card);

        // Actions
        TextView refreshBtn = makeActionButton("Refresh GPS & Weather Now", 0xFF1C2736, 0xFF93C5FD);
        setBottomMargin(refreshBtn, 14);
        refreshBtn.setOnClickListener(v -> triggerGpsRefresh(true));
        contentContainer.addView(refreshBtn);

        contentContainer.addView(sectionTitle("Home Screen Widgets"));
        TextView pinV2 = makeDashboardVersionButton(
                WidgetPrefs.DASH_MODE_V2, PulseDashboardV2WidgetProvider.class,
                "Clean Dashboard V2 (4x2)", 0xFF24221F, 0xFFE6DDD0);
        setBottomMargin(pinV2, 10);
        contentContainer.addView(pinV2);

        contentContainer.addView(makeDashboardVersionButton(
                WidgetPrefs.DASH_MODE_V1, PulseDashboardWidgetProvider.class,
                "Full Bento Dashboard V1 (4x2)", 0xFF1E3248, 0xFF93C5FD));
    }

    // ==================== TAB 2: SALAH ====================
    private void buildSalahTab() {
        double lat = WidgetPrefs.getLat(this);
        double lon = WidgetPrefs.getLon(this);
        String city = WidgetPrefs.getCityName(this);
        PrayerTimeCalculator.PrayerTimes pt = PrayerTimeCalculator.calculateForNow(lat, lon);
        String qibla = PrayerTimeCalculator.computeQiblaDirection(lat, lon);

        // Islamic Emerald & Gold Schedule Card
        LinearLayout card = makeCard(0xFF0E241E, 0x4DE6C26E);

        TextView head = new TextView(this);
        head.setText("☾  " + pt.names[pt.nextIndex] + "  " + pt.formatTime(pt.nextIndex) + "  •  " + pt.formatCountdown());
        head.setTextColor(0xFFE6C26E);
        head.setTextSize(17);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(head);

        TextView meta = new TextView(this);
        meta.setText(city + "  •  " + pt.hijriDate + "\nQibla Direction: " + qibla);
        meta.setTextColor(0xCCF8F5EC);
        meta.setTextSize(12);
        meta.setPadding(0, dp(6), 0, dp(14));
        card.addView(meta);

        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 5; i++) {
            boolean isNext = (i == pt.nextIndex);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setPadding(dp(4), dp(10), dp(4), dp(10));

            GradientDrawable pill = new GradientDrawable();
            pill.setCornerRadius(dp(12));
            pill.setColor(isNext ? 0xFFE6C26E : 0x1AFFFFFF);
            col.setBackground(pill);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(5);
            col.setLayoutParams(lp);

            TextView lbl = new TextView(this);
            lbl.setText(pt.names[i]);
            lbl.setTextSize(10);
            lbl.setTextColor(isNext ? 0xFF0E241E : 0xB8F8F5EC);
            lbl.setGravity(Gravity.CENTER);
            col.addView(lbl);

            TextView val = new TextView(this);
            val.setText(pt.formatTime(i));
            val.setTextSize(12);
            val.setTypeface(Typeface.DEFAULT_BOLD);
            val.setTextColor(isNext ? 0xFF0E241E : 0xFFF8F5EC);
            val.setGravity(Gravity.CENTER);
            col.addView(val);

            strip.addView(col);
        }
        card.addView(strip);
        contentContainer.addView(card);

        // GPS Refresh
        TextView gpsBtn = makeActionButton("Update GPS Location (" + city + ")", 0xFF173028, 0xFFE6C26E);
        setBottomMargin(gpsBtn, 14);
        gpsBtn.setOnClickListener(v -> triggerGpsRefresh(false));
        contentContainer.addView(gpsBtn);

        contentContainer.addView(sectionTitle("Home Screen Widget"));
        contentContainer.addView(makePinButton(
                PulsePrayerWidgetProvider.class, "Salah Times Widget (4x2)", 0xFF1A3A30, 0xFFE6C26E));
    }

    // ==================== TAB 3: MUSIC ====================
    private void buildMusicTab() {
        MediaState st = MediaListenerService.getCachedState();
        boolean granted = isNotificationListenerEnabled();

        // Now Playing Card
        LinearLayout card = makeCard(0xFF171D28, 0x337CA7FF);
        TextView badge = new TextView(this);
        badge.setText((st.isPlaying ? "▶ PLAYING  •  " : "❚❚ IDLE  •  ") + (st.sourceName != null ? st.sourceName.toUpperCase(Locale.ROOT) : "PULSE"));
        badge.setTextColor(0xFF7CA7FF);
        badge.setTextSize(11);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(badge);

        TextView track = new TextView(this);
        track.setText(st.title);
        track.setTextColor(Color.WHITE);
        track.setTextSize(18);
        track.setTypeface(Typeface.DEFAULT_BOLD);
        track.setPadding(0, dp(6), 0, dp(2));
        card.addView(track);

        TextView artist = new TextView(this);
        artist.setText(st.artist);
        artist.setTextColor(0xFFA0AEC0);
        artist.setTextSize(13);
        card.addView(artist);
        contentContainer.addView(card);

        if (!granted) {
            TextView permBtn = makeActionButton("Grant Notification Access (Required)", 0xFF7CA7FF, 0xFF0A1429);
            setBottomMargin(permBtn, 14);
            permBtn.setOnClickListener(v ->
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            contentContainer.addView(permBtn);
        }

        contentContainer.addView(sectionTitle("Home Screen Widgets"));
        TextView pinExp = makePinButton(
                PulseExpandedWidgetProvider.class, "Music Widget (4x2)", 0xFF232B3A, Color.WHITE);
        setBottomMargin(pinExp, 10);
        contentContainer.addView(pinExp);

        contentContainer.addView(makePinButton(
                PulseCompactWidgetProvider.class, "Compact Music Widget (4x1)", 0xFF232B3A, Color.WHITE));
    }

    // ==================== TAB 4: STYLE & SETTINGS ====================
    private void buildStyleTab() {
        contentContainer.addView(sectionTitle("Global Widget Theme"));

        String[] styleNames = {
                "Wallpaper Monet (Pure Dark #171717)",
                "Material You (Unified System Dynamic)",
                "Nothing OS (Matte Dark + Red)",
                "Minimal Glass (Frosted Translucent)"
        };
        String[] styleDescs = {
                "Pure matte dark #171717 cards + warm wallpaper accent on all widgets",
                "Consistent Android Material You tonal surface & accent across all widgets",
                "Deep matte #141414 cards with signature red accents",
                "Semi-transparent dark glass that blends with your wallpaper"
        };
        int[] styleValues = {
                WidgetPrefs.STYLE_MONET,
                WidgetPrefs.STYLE_MATERIAL_YOU,
                WidgetPrefs.STYLE_NOTHING,
                WidgetPrefs.STYLE_GLASS
        };
        int currentStyle = WidgetPrefs.getStyle(this);

        for (int i = 0; i < styleNames.length; i++) {
            final int styleVal = styleValues[i];
            boolean selected = (styleVal == currentStyle);
            LinearLayout option = new LinearLayout(this);
            option.setOrientation(LinearLayout.VERTICAL);
            option.setPadding(dp(16), dp(14), dp(16), dp(14));

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(16));
            bg.setColor(selected ? 0xFF1A2836 : 0xFF141920);
            bg.setStroke(dp(selected ? 2 : 1), selected ? 0xFF5EEAD4 : 0xFF232C36);
            option.setBackground(bg);

            setBottomMargin(option, 10);
            option.setOnClickListener(v -> {
                WidgetPrefs.setStyle(this, styleVal);
                MediaListenerService.refreshNow(this);
                renderCurrentTab();
                Toast.makeText(this, "Theme applied to all widgets", Toast.LENGTH_SHORT).show();
            });

            TextView t = new TextView(this);
            t.setText((selected ? "●  " : "○  ") + styleNames[i]);
            t.setTextColor(selected ? Color.WHITE : 0xFFB8C4D0);
            t.setTextSize(14);
            t.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            option.addView(t);

            TextView d = new TextView(this);
            d.setText(styleDescs[i]);
            d.setTextColor(0xFF7D8B99);
            d.setTextSize(11);
            d.setPadding(dp(18), dp(3), 0, 0);
            option.addView(d);

            contentContainer.addView(option);
        }

        contentContainer.addView(sectionTitle("System & Permissions"));
        LinearLayout statusCard = makeCard(0xFF141920, 0xFF232C36);

        boolean notifOk = isNotificationListenerEnabled();
        boolean gpsOk = LocationHelper.hasLocationPermission(this);

        TextView s1 = new TextView(this);
        s1.setText((notifOk ? "✓  Notification Access: Active" : "⚠  Notification Access: Not Granted"));
        s1.setTextColor(notifOk ? 0xFF6EE7B7 : 0xFFFBBF24);
        s1.setTextSize(13);
        s1.setTypeface(Typeface.DEFAULT_BOLD);
        statusCard.addView(s1);

        TextView s2 = new TextView(this);
        s2.setText((gpsOk ? "✓  GPS Location: " + WidgetPrefs.getCityName(this) : "⚠  GPS Location: Not Granted"));
        s2.setTextColor(gpsOk ? 0xFF6EE7B7 : 0xFFFBBF24);
        s2.setTextSize(13);
        s2.setTypeface(Typeface.DEFAULT_BOLD);
        s2.setPadding(0, dp(8), 0, 0);
        statusCard.addView(s2);

        int totalWidgets = getPlacedWidgetCount(PulseDashboardWidgetProvider.class)
                + getPlacedWidgetCount(PulseDashboardV2WidgetProvider.class)
                + getPlacedWidgetCount(PulsePrayerWidgetProvider.class)
                + getPlacedWidgetCount(PulseExpandedWidgetProvider.class)
                + getPlacedWidgetCount(PulseCompactWidgetProvider.class);

        TextView s3 = new TextView(this);
        s3.setText("●  Active Pulse Widgets on Home Screen: " + totalWidgets);
        s3.setTextColor(0xFFA0AEC0);
        s3.setTextSize(12);
        s3.setPadding(0, dp(8), 0, 0);
        statusCard.addView(s3);

        contentContainer.addView(statusCard);
    }

    // ==================== HELPERS ====================
    private void triggerGpsRefresh(boolean includeWeather) {
        if (!LocationHelper.hasLocationPermission(this)) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_LOCATION);
            return;
        }
        Toast.makeText(this, includeWeather ? "Refreshing GPS & Weather..." : "Refreshing GPS Location...", Toast.LENGTH_SHORT).show();
        LocationHelper.requestFreshLocation(this, () -> {
            if (includeWeather) {
                DashboardHelper.fetchWeatherIfNeeded(this, true);
            }
            runOnUiThread(() -> {
                PrayerWidgetRenderer.updateAll(this);
                DashboardWidgetRenderer.updateAll(this);
                renderCurrentTab();
                Toast.makeText(this, "Updated for " + WidgetPrefs.getCityName(this), Toast.LENGTH_SHORT).show();
            });
        });
    }

    private TextView makeDashboardVersionButton(
            int targetMode, Class<?> providerClass, String label, int defaultBg, int defaultText) {
        TextView btn = makeActionButton("", defaultBg, defaultText);
        int activeThisMode = countDashboardMode(targetMode);
        int totalDash = getAllDashboardWidgetIds().length;

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        if (activeThisMode > 0) {
            bg.setColor(0xFF142B22);
            bg.setStroke(dp(1), 0xFF6EE7B7);
            btn.setBackground(bg);
            btn.setText("✓  " + label + "  •  " + activeThisMode + " active");
            btn.setTextColor(0xFF6EE7B7);
        } else if (totalDash > 0) {
            bg.setColor(defaultBg);
            bg.setStroke(dp(1), defaultText);
            btn.setBackground(bg);
            btn.setText("⇄  Switch / Add " + label);
            btn.setTextColor(defaultText);
        } else {
            bg.setColor(defaultBg);
            btn.setBackground(bg);
            btn.setText("+  Add " + label);
            btn.setTextColor(defaultText);
        }

        btn.setOnClickListener(v -> handleDashboardVersionClick(targetMode, providerClass, label));
        return btn;
    }

    private void handleDashboardVersionClick(int targetMode, Class<?> providerClass, String label) {
        int[] allDashIds = getAllDashboardWidgetIds();
        int activeThisMode = countDashboardMode(targetMode);

        if (allDashIds.length == 0) {
            doPinWidget(providerClass, label);
            return;
        }

        if (activeThisMode == 0) {
            // Changing version -> ask Replace Existing vs Create New
            new AlertDialog.Builder(this)
                    .setTitle("Switch Dashboard Version?")
                    .setMessage("You already have " + allDashIds.length
                            + " Dashboard widget(s) on your Home Screen. Replace existing in-place with "
                            + label + ", or create a new widget?")
                    .setPositiveButton("Replace Existing", (d, w) -> {
                        for (int id : allDashIds) {
                            WidgetPrefs.setDashboardModeForId(this, id, targetMode);
                        }
                        DashboardWidgetRenderer.updateAll(this);
                        renderCurrentTab();
                        Toast.makeText(this, "✓ Switched existing widget to " + label + "!", Toast.LENGTH_SHORT).show();
                    })
                    .setNeutralButton("Create New", (d, w) -> doPinWidget(providerClass, label))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            // Same version already active -> ask if create another
            new AlertDialog.Builder(this)
                    .setTitle("Create Another Widget?")
                    .setMessage("You already have " + activeThisMode + " " + label
                            + " widget(s) on your Home Screen. Do you want to create another one?")
                    .setPositiveButton("Yes, Create New", (d, w) -> doPinWidget(providerClass, label))
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    private int[] getAllDashboardWidgetIds() {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        int[] ids1 = awm.getAppWidgetIds(new ComponentName(this, PulseDashboardWidgetProvider.class));
        int[] ids2 = awm.getAppWidgetIds(new ComponentName(this, PulseDashboardV2WidgetProvider.class));
        int n1 = ids1 != null ? ids1.length : 0;
        int n2 = ids2 != null ? ids2.length : 0;
        int[] all = new int[n1 + n2];
        if (n1 > 0) System.arraycopy(ids1, 0, all, 0, n1);
        if (n2 > 0) System.arraycopy(ids2, 0, all, n1, n2);
        return all;
    }

    private int countDashboardMode(int targetMode) {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        int count = 0;
        int[] ids1 = awm.getAppWidgetIds(new ComponentName(this, PulseDashboardWidgetProvider.class));
        if (ids1 != null) {
            for (int id : ids1) {
                if (WidgetPrefs.getDashboardModeForId(this, id, WidgetPrefs.DASH_MODE_V1) == targetMode) count++;
            }
        }
        int[] ids2 = awm.getAppWidgetIds(new ComponentName(this, PulseDashboardV2WidgetProvider.class));
        if (ids2 != null) {
            for (int id : ids2) {
                if (WidgetPrefs.getDashboardModeForId(this, id, WidgetPrefs.DASH_MODE_V2) == targetMode) count++;
            }
        }
        return count;
    }

    private TextView makePinButton(Class<?> providerClass, String label, int defaultBg, int defaultText) {
        TextView btn = makeActionButton("", defaultBg, defaultText);
        int count = getPlacedWidgetCount(providerClass);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        if (count > 0) {
            bg.setColor(0xFF142B22);
            bg.setStroke(dp(1), 0xFF6EE7B7);
            btn.setBackground(bg);
            btn.setText("✓  " + label + "  •  " + count + " on Home");
            btn.setTextColor(0xFF6EE7B7);
        } else {
            bg.setColor(defaultBg);
            btn.setBackground(bg);
            btn.setText("+  Add " + label);
            btn.setTextColor(defaultText);
        }
        btn.setOnClickListener(v -> requestPinWithFeedback(providerClass, label));
        return btn;
    }

    private int getPlacedWidgetCount(Class<?> providerClass) {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        int[] ids = awm.getAppWidgetIds(new ComponentName(this, providerClass));
        return ids != null ? ids.length : 0;
    }

    private void requestPinWithFeedback(Class<?> providerClass, String label) {
        int count = getPlacedWidgetCount(providerClass);
        if (count > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Create Another Widget?")
                    .setMessage("You already have " + count + " " + label + " widget(s) on your Home Screen. Do you want to add another one?")
                    .setPositiveButton("Yes, Add Another", (d, w) -> doPinWidget(providerClass, label))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            doPinWidget(providerClass, label);
        }
    }

    private void doPinWidget(Class<?> providerClass, String label) {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, providerClass);
        if (!awm.isRequestPinAppWidgetSupported()) {
            Toast.makeText(this, "Launcher doesn't support auto-pin. Add from Home Screen -> Widgets.", Toast.LENGTH_LONG).show();
            return;
        }

        final int beforeCount = getPlacedWidgetCount(providerClass);
        final boolean[] toasted = {false};

        Intent pinnedIntent = new Intent(this, MediaControlReceiver.class);
        pinnedIntent.setAction(MediaControlReceiver.ACTION_WIDGET_PINNED);
        PendingIntent callback = PendingIntent.getBroadcast(
                this,
                providerClass.hashCode() & 0xFFFF,
                pinnedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        boolean sent = awm.requestPinAppWidget(provider, null, callback);
        if (!sent) {
            Toast.makeText(this, "Failed to request widget pin.", Toast.LENGTH_SHORT).show();
            return;
        }

        Runnable verifyFast = () -> {
            if (isFinishing() || toasted[0]) return;
            if (getPlacedWidgetCount(providerClass) > beforeCount) {
                toasted[0] = true;
                renderCurrentTab();
                Toast.makeText(this, "✓ " + label + " added to Home Screen!", Toast.LENGTH_SHORT).show();
            }
        };

        Runnable verifyFinal = () -> {
            if (isFinishing() || toasted[0]) return;
            renderCurrentTab();
            if (getPlacedWidgetCount(providerClass) > beforeCount) {
                toasted[0] = true;
                Toast.makeText(this, "✓ " + label + " added to Home Screen!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Widget not added. Try Home Screen -> Widgets -> Pulse.", Toast.LENGTH_SHORT).show();
            }
        };

        contentContainer.postDelayed(verifyFast, 650);
        contentContainer.postDelayed(verifyFinal, 1800);
    }

    private LinearLayout makeMetricPill(String label, String value, int accent, boolean addLeftMargin) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(4), dp(8), dp(4), dp(8));

        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(12));
        pill.setColor(0x18FFFFFF);
        col.setBackground(pill);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (addLeftMargin) lp.leftMargin = dp(6);
        col.setLayoutParams(lp);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(accent);
        v.setTextSize(13);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        col.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(0xFF94A3B8);
        l.setTextSize(10);
        l.setGravity(Gravity.CENTER);
        col.addView(l);

        return col;
    }

    private boolean isNotificationListenerEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(bgColor);
        bg.setStroke(dp(1), strokeColor);
        card.setBackground(bg);
        setBottomMargin(card, 16);
        return card;
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF8E9AA8);
        tv.setTextSize(12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(4), 0, dp(10));
        return tv;
    }

    private TextView makeActionButton(String text, int bgColor, int textColor) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(13);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(bgColor);
        btn.setBackground(bg);
        return btn;
    }

    private void setBottomMargin(View v, int dpVal) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(dpVal);
        v.setLayoutParams(lp);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
