package eg.train;

import java.util.Calendar;
import java.util.Date;

/**
 * Text helpers: Arabic time formats, station-name normalisation, durations.
 *
 * Normalisation is the heart of the search: the timetable spells stations in several
 * ways and the user types yet another, so every comparison runs both sides through
 * {@link #norm} (alef/hamza forms, alef maqsura, teh marbuta, tashkeel, tatweel).
 */
final class Fmt {

    /** Full weekday names, indexed by Calendar.DAY_OF_WEEK - 1 (Sunday first). */
    static final String[] WEEK = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    /** Short weekday names used inside "شغال يوم ..." notes. */
    static final String[] DAY = {"الحد", "الاتنين", "الثلاث", "الأربع", "الخميس", "الجمعة", "السبت"};

    private Fmt() {
    }

    /** "14:05" -> "2:05 م". */
    static String ar(String hhmm) {
        if (hhmm == null || hhmm.length() == 0) return "";
        String[] parts = hhmm.split(":");
        int hour = 0;
        try {
            hour = Integer.parseInt(parts[0].trim());
        } catch (Exception ignored) {
        }
        String minute;
        if (parts.length <= 1) {
            minute = "00";
        } else if (parts[1].length() == 1) {
            minute = "0" + parts[1];
        } else {
            minute = parts[1];
        }
        int hour12 = hour % 12;
        if (hour12 == 0) hour12 = 12;
        return hour12 + ":" + minute + " " + (hour < 12 ? "ص" : "م");
    }

    static String dayName(int dayIndex) {
        return (dayIndex < 0 || dayIndex >= 7) ? "" : DAY[dayIndex];
    }

    /**
     * The per-run weekday note shown under a departure: null when the run operates every
     * day (or on no day at all), otherwise "شغال يوم X وY بس" or the Friday note.
     */
    static String daysNote(int[] days, boolean noFriday) {
        if (days == null) {
            return noFriday ? "مش شغال يوم الجمعة" : null;
        }
        boolean[] seen = new boolean[7];
        int distinct = 0;
        for (int d : days) {
            if (d >= 0 && d < 7 && !seen[d]) {
                seen[d] = true;
                distinct++;
            }
        }
        if (distinct == 7 || distinct == 0) return null;
        StringBuilder sb = new StringBuilder("شغال يوم ");
        boolean first = true;
        for (int d = 0; d < 7; d++) {
            if (!seen[d]) continue;
            if (!first) sb.append(" و");
            sb.append(dayName(d));
            first = false;
        }
        return sb.append(" بس").toString();
    }

    /** Display form of a station name: no tatweel, and the old "المطريه دقهليه" reads "المطريه". */
    static String disp(String name) {
        return name == null ? "" : stripTatweel(name).replace("المطريه دقهليه", "المطريه");
    }

    /** 2400 -> "2.4 كم", 640 -> "650 متر". */
    static String dist(double meters) {
        if (meters >= 1000d) {
            return (Math.round(meters / 100d) / 10d) + " كم";
        }
        return (Math.round(meters / 50d) * 50) + " متر";
    }

    static String dmy(Calendar c) {
        return pad(c.get(5)) + "-" + pad(c.get(2) + 1) + "-" + c.get(1);
    }

    static String dmy(Date date) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        return dmy(c);
    }

    static String stripTatweel(String s) {
        return s == null ? "" : s.replace("ـ", "");
    }

    /** Ride length between two clock strings, wrapping past midnight. */
    static String dur(String from, String to) {
        int minutes = mins(to) - mins(from);
        if (minutes < 0) minutes += 1440;
        return (minutes / 60) + "س " + pad(minutes % 60) + "د";
    }

    /** Wraps a value in isolate marks so a number keeps its direction inside RTL text. */
    static String iso(String s) {
        return (s == null || s.length() == 0) ? "" : "\u2068" + s + "\u2069";
    }

    /** "07:35" -> 455. Never negative; malformed input reads as midnight. */
    static int mins(String hhmm) {
        if (hhmm == null) return 0;
        String[] parts = hhmm.split(":");
        int hour = 0;
        int minute = 0;
        try {
            hour = Integer.parseInt(parts[0].trim());
        } catch (Exception ignored) {
        }
        if (parts.length > 1) {
            try {
                minute = Integer.parseInt(parts[1].trim());
            } catch (Exception ignored) {
            }
        }
        return hour * 60 + minute;
    }

    /** True when the station name matches a normalised query, with or without a leading "ال". */
    static boolean nameHit(String station, String normalisedQuery) {
        String name = norm(disp(station));
        if (name.contains(normalisedQuery)) return true;
        String bare = stripAl(normalisedQuery);
        return bare.length() > 0 && stripAl(name).contains(bare);
    }

    /** Canonical form used for every station comparison and every search key. */
    static String norm(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 1611 && c <= 1618) || c == 1600) continue;      // tashkeel + tatweel
            if (c == 1571 || c == 1573 || c == 1570 || c == 1649) c = 1575; // أ إ آ ٱ -> ا
            if (c == 1609) c = 1610;                                   // ى -> ي
            if (c == 1577) c = 1607;                                   // ة -> ه
            out.append(c);
        }
        return out.toString().replaceAll("\\s+", " ").trim();
    }

    static String pad(int value) {
        return (value < 10 ? "0" : "") + value;
    }

    /** Drops a leading definite article so "المطريه" and "مطريه" match. */
    static String stripAl(String s) {
        if (s == null || s.length() <= 2 || !s.startsWith("ال")) return s;
        return s.substring(2);
    }
}
