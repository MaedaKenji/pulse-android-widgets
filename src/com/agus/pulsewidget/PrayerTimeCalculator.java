package com.agus.pulsewidget;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Offline astronomical prayer time calculator using Kemenag RI standard:
 * Fajr angle: 20.0 deg, Isha angle: 18.0 deg, Shafi'i Asr (shadow = 1),
 * +2 minutes Kemenag ihtiyat buffer.
 */
public class PrayerTimeCalculator {

    public static class PrayerTimes {
        public final int[] minutesOfDay = new int[5]; // Subuh, Dzuhur, Ashar, Maghrib, Isya
        public final String[] names = {"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"};
        public int nextIndex = 0;
        public int minutesUntilNext = 0;
        public String hijriDate = "";

        public String formatTime(int idx) {
            int m = minutesOfDay[idx];
            int hh = (m / 60) % 24;
            int mm = m % 60;
            return String.format(java.util.Locale.ROOT, "%02d:%02d", hh, mm);
        }

        public String formatCountdown() {
            int mins = Math.max(0, minutesUntilNext);
            int h = mins / 60;
            int m = mins % 60;
            if (h > 0 && m > 0) return "in " + h + "h " + m + "m";
            if (h > 0) return "in " + h + "h";
            if (m > 0) return "in " + m + "m";
            return "now";
        }
    }

    public static PrayerTimes calculateForNow(double lat, double lon) {
        Calendar cal = Calendar.getInstance();
        PrayerTimes pt = calculateForDate(cal, lat, lon);

        int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int nextIdx = -1;
        for (int i = 0; i < 5; i++) {
            if (pt.minutesOfDay[i] > nowMin) {
                nextIdx = i;
                break;
            }
        }

        if (nextIdx >= 0) {
            pt.nextIndex = nextIdx;
            pt.minutesUntilNext = pt.minutesOfDay[nextIdx] - nowMin;
        } else {
            // After Isya -> next prayer is tomorrow's Subuh
            Calendar tomorrow = (Calendar) cal.clone();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            PrayerTimes tomorrowPt = calculateForDate(tomorrow, lat, lon);
            pt.nextIndex = 0;
            pt.minutesUntilNext = (24 * 60 - nowMin) + tomorrowPt.minutesOfDay[0];
        }

        pt.hijriDate = computeHijriDate(cal);
        return pt;
    }

    private static PrayerTimes calculateForDate(Calendar cal, double lat, double lon) {
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);

        TimeZone tz = cal.getTimeZone();
        double tzHours = tz.getOffset(cal.getTimeInMillis()) / 3600000.0;

        double jd = julianDate(year, month, day) - lon / (15.0 * 24.0);

        // Solar coordinates (NOAA / Jean Meeus approximation)
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double L = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * d;

        double ra = darctan2(dcos(e) * dsin(L), dcos(L)) / 15.0;
        double eqTime = q / 15.0 - fixHour(ra);
        double decl = darcsin(dsin(e) * dsin(L));

        double dhuhr = fixHour(12.0 + tzHours - lon / 15.0 - eqTime);

        // Kemenag RI angles: Fajr 20°, Maghrib 0.833°, Isha 18°
        double fajr = dhuhr - sunAngleTime(20.0, lat, decl);
        double asr = dhuhr + asrTime(1.0, lat, decl); // Shafi'i
        double maghrib = dhuhr + sunAngleTime(0.833, lat, decl);
        double isha = dhuhr + sunAngleTime(18.0, lat, decl);

        // Kemenag RI ihtiyat (+2 min safety margin)
        PrayerTimes pt = new PrayerTimes();
        pt.minutesOfDay[0] = toMinutes(fajr) + 2;
        pt.minutesOfDay[1] = toMinutes(dhuhr) + 2;
        pt.minutesOfDay[2] = toMinutes(asr) + 2;
        pt.minutesOfDay[3] = toMinutes(maghrib) + 2;
        pt.minutesOfDay[4] = toMinutes(isha) + 2;
        return pt;
    }

    private static double sunAngleTime(double angle, double lat, double decl) {
        double num = -dsin(angle) - dsin(lat) * dsin(decl);
        double den = dcos(lat) * dcos(decl);
        double cosVal = Math.max(-1.0, Math.min(1.0, num / den));
        return darccos(cosVal) / 15.0;
    }

    private static double asrTime(double factor, double lat, double decl) {
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(angle, lat, decl);
    }

    private static int toMinutes(double hours) {
        double h = fixHour(hours);
        return ((int) Math.round(h * 60.0)) % (24 * 60);
    }

    private static double julianDate(int y, int m, int d) {
        if (m <= 2) {
            y -= 1;
            m += 12;
        }
        int A = y / 100;
        int B = 2 - A + A / 4;
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
    }

    private static String computeHijriDate(Calendar cal) {
        int y = cal.get(Calendar.YEAR);
        int m = cal.get(Calendar.MONTH) + 1;
        int d = cal.get(Calendar.DAY_OF_MONTH);

        // Tabular Islamic calendar conversion
        int jd = (int) Math.floor(julianDate(y, m, d) + 0.5);
        int l = jd - 1948440 + 10632;
        int n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        int j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int hMonth = (24 * l) / 709;
        int hDay = l - (709 * hMonth) / 24;
        int hYear = 30 * n + j - 30;

        String[] months = {
                "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
                "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban",
                "Ramadhan", "Syawal", "Dzulqaidah", "Dzulhijjah"
        };
        String mName = (hMonth >= 1 && hMonth <= 12) ? months[hMonth - 1] : "";
        return hDay + " " + mName + " " + hYear + " H";
    }

    public static String computeQiblaDirection(double lat, double lon) {
        double kaabaLat = Math.toRadians(21.422487);
        double kaabaLon = Math.toRadians(39.826206);
        double userLat = Math.toRadians(lat);
        double userLon = Math.toRadians(lon);
        double dLon = kaabaLon - userLon;

        double y = Math.sin(dLon) * Math.cos(kaabaLat);
        double x = Math.cos(userLat) * Math.sin(kaabaLat)
                - Math.sin(userLat) * Math.cos(kaabaLat) * Math.cos(dLon);
        double bearing = (Math.toDegrees(Math.atan2(y, x)) + 360.0) % 360.0;
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        String compass = dirs[(int) Math.round(bearing / 45.0) % 8];
        return String.format(java.util.Locale.ROOT, "%.0f° %s", bearing, compass);
    }

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double darcsin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double darccos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double darctan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double darccot(double x) { return Math.toDegrees(Math.atan(1.0 / x)); }
    private static double fixAngle(double a) { a = a - 360.0 * Math.floor(a / 360.0); return a < 0 ? a + 360.0 : a; }
    private static double fixHour(double a) { a = a - 24.0 * Math.floor(a / 24.0); return a < 0 ? a + 24.0 : a; }
}
