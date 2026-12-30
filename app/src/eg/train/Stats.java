package eg.train;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.UUID;

/**
 * Anonymous usage counting. Nothing here identifies a person: no name, no number, no fixed
 * device id, and every request fails silently.
 *
 * Two sinks:
 * <ul>
 *   <li>GoatCounter — the counter the owner reads (opens, installs, model, governorate,
 *       searches, session length). The open event carries the version and Android level as
 *       {@code open/<versionName>-a<sdk>}.</li>
 *   <li>Firebase Analytics (GA4) — the events go through the Firebase SDK, never through a
 *       hand-built measurement-protocol request. The SDK also records the automatic events
 *       GA4 counts people with ({@code first_open}, {@code session_start},
 *       {@code user_engagement}), and it only does that once the SDK is actually created, so
 *       {@link #firebase(Context)} runs at every launch and every event goes through
 *       {@link #sdk(Context)}.</li>
 * </ul>
 */
final class Stats {

    private static final String COUNTER = "https://egtrain.goatcounter.com/count?";
    private static final String PREFS = "egt_stats";
    private static final String TAG = "EG.Train";
    private static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private static String lastPair = "";

    private Stats() {
    }

    // ------------------------------------------------------------------ lifecycle events

    /** App opened: counter hits, the install event once, and the network-region lookup. */
    static void ping(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = context.getSharedPreferences("egt_ui", 0);
                    boolean first = !prefs.getBoolean("seen", false);
                    if (first) prefs.edit().putBoolean("seen", true).apply();
                    send(COUNTER + "p=%2Fopen%2F" + tag(context) + "&t=open");
                    send(COUNTER + "p=%2Fmodel%2F" + model() + "&t=model");
                    if (first) send(COUNTER + "p=%2Finstall&t=install&e=true");
                    ga(context, "app_open", null);
                    lookupGovernorate(context);
                    if (gov(context).length() > 0) deviceHit(context);
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    /**
     * Starts Firebase Analytics for this launch.
     *
     * <p>Creating the SDK instance is what makes it record its own automatic events
     * ({@code first_open} on the first launch after install, then {@code session_start} and
     * {@code user_engagement}). Those are the events GA4 builds its user counts from, so this
     * has to run on every launch even when the user never searches.
     */
    static void firebase(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                sdk(context);
            }
        }).start();
    }

    /** A search happened: one counter hit per distinct pair, plus a GA4 event. */
    static void search(final Context context, final String from, final String to) {
        if (from == null || to == null || from.length() == 0 || to.length() == 0) return;
        String pair = from + ">" + to;
        if (pair.equals(lastPair)) return;
        lastPair = pair;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    send(COUNTER + "p=%2Fsearch%2F" + encode(from) + "-" + encode(to) + "&t=search");
                } catch (Throwable ignored) {
                }
                Bundle params = new Bundle();
                params.putString("from", from);
                params.putString("to", to);
                ga(context, "search", params);
            }
        }).start();
    }

    /** How long the app stayed in the foreground, in a coarse bucket. */
    static void session(final Context context, final long millis) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    send(COUNTER + "p=%2Fsession%2F" + bucket(millis) + "&t=session&e=true");
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    // ------------------------------------------------------------------ counter details

    /** "1.9.13-a34": the version the user is on, plus the Android API level. */
    static String tag(Context context) {
        String version;
        try {
            version = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            version = "";
        }
        if (version == null || version.length() == 0) version = "unknown";
        return version.replace('/', '-') + "-a" + Build.VERSION.SDK_INT;
    }

    static String model() {
        String model = Build.MODEL;
        String trimmed = model == null ? "unknown" : model.trim();
        return (trimmed.length() == 0 ? "unknown" : trimmed).replaceAll("[^A-Za-z0-9._-]", "-");
    }

    static String bucket(long millis) {
        long seconds = millis / 1000;
        if (seconds < 15) return "under15s";
        if (seconds < 30) return "15-30s";
        if (seconds < 60) return "30-60s";
        if (seconds < 180) return "1-3m";
        if (seconds < 600) return "3-10m";
        if (seconds < 1800) return "10-30m";
        return "30m+";
    }

    static String slug(String value) {
        if (value == null) return "";
        return value.trim().replaceAll("\\s+", "-").replaceAll("[^\\p{L}\\p{N}._-]", "");
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20");
        } catch (Throwable ignored) {
            return "unknown";
        }
    }

    /**
     * The governorate the phone itself reported, or "". Read from its own key: an older build
     * stored an IP-derived region under "gov", and that value must never be reused as a place.
     */
    static String gov(Context context) {
        try {
            return context.getSharedPreferences(PREFS, 0).getString("gov_name", "");
        } catch (Throwable ignored) {
            return "";
        }
    }

    /**
     * Names the governorate from the position the phone already knows, and counts it.
     *
     * <p>Only a last known position is read: the app never asks for a new fix for statistics, and
     * never asks for the location permission here. If the user has not already allowed location
     * for the trip feature, there is no position, and then there is no governorate at all - the
     * row goes out without one. Nothing is guessed and no service is asked.
     */
    private static void lookupGovernorate(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
                    prefs.edit().remove("gov").apply();
                    String known = gov(context);
                    if (known.length() == 0) {
                        int granted;
                        try {
                            granted = context.checkSelfPermission(
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION);
                        } catch (Throwable tooOld) {
                            granted = -1;
                        }
                        if (granted != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
                        android.location.LocationManager manager =
                                (android.location.LocationManager) context.getSystemService(
                                        Context.LOCATION_SERVICE);
                        if (manager == null) return;
                        android.location.Location best = null;
                        String[] providers = new String[]{
                                android.location.LocationManager.GPS_PROVIDER,
                                android.location.LocationManager.NETWORK_PROVIDER,
                                android.location.LocationManager.PASSIVE_PROVIDER};
                        for (int i = 0; i < providers.length; i++) {
                            android.location.Location location;
                            try {
                                location = manager.getLastKnownLocation(providers[i]);
                            } catch (Throwable denied) {
                                location = null;
                            }
                            if (location != null && (best == null || location.getTime() > best.getTime())) {
                                best = location;
                            }
                        }
                        if (best == null) return;
                        known = Geo.governorateFor(best.getLatitude(), best.getLongitude());
                        if (known.length() == 0) return;
                        prefs.edit().putString("gov_name", known).apply();
                        send(COUNTER + "p=%2Fgov%2F" + encode(known) + "&t=gov");
                    }
                    deviceHit(context);
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    // ------------------------------------------------------------------ device count

    /**
     * A random id made on this device and kept in local preferences. It is not the Android device
     * id, not the advertising id and not derived from anything about the phone: a fresh install
     * makes a new one. It exists only so the owner can count distinct devices.
     */
    static String deviceId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        String id = prefs.getString("dev", "");
        if (id != null && id.length() > 0) return id;
        String created = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        prefs.edit().putString("dev", created).apply();
        return created;
    }

    /**
     * One counter hit per device per day: {@code /dev/<id>/<model>}. One row per device, so the
     * owner can count devices per day or month and read the model off the same row. No place is
     * written here: the IP region is counted separately, under its own name. Skipped when it
     * already ran today.
     */
    static void deviceHit(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
                    String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                            .format(new java.util.Date());
                    if (today.equals(prefs.getString("dev_day", ""))) return;
                    String path = "%2Fdev%2F" + deviceId(context) + "%2F" + model();
                    prefs.edit().putString("dev_day", today).apply();
                    send(COUNTER + "p=" + path + "&t=dev");
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    // ------------------------------------------------------------------ Firebase Analytics

    /**
     * The Firebase Analytics instance, with Firebase itself initialised first.
     *
     * <p>The app is built without the Google Services plugin, so nothing initialises Firebase
     * for it: {@link Fcm#init(Context)} creates the default app from the values in
     * {@code res/values/strings.xml}. Doing that here, before the instance is asked for, is what
     * keeps an analytics call from racing the push-notification start-up on its own thread and
     * dying with "Default FirebaseApp is not initialized in this process".
     *
     * @return the SDK instance, or null when Firebase cannot start (the app carries on either
     *         way; a missing SDK must never affect the timetable).
     */
    private static com.google.firebase.analytics.FirebaseAnalytics sdk(Context context) {
        try {
            Fcm.init(context);
            return com.google.firebase.analytics.FirebaseAnalytics.getInstance(context);
        } catch (Throwable failure) {
            android.util.Log.w(TAG, "Firebase Analytics is not available", failure);
            return null;
        }
    }

    /**
     * One Firebase Analytics (GA4) event. The SDK itself adds the device model, the Android
     * version and the country, so nothing here repeats them.
     */
    private static void ga(Context context, String name, Bundle params) {
        com.google.firebase.analytics.FirebaseAnalytics analytics = sdk(context);
        if (analytics == null) return;
        try {
            analytics.logEvent(name, params);
        } catch (Throwable failure) {
            android.util.Log.w(TAG, "analytics event dropped: " + name, failure);
        }
    }

    // ------------------------------------------------------------------ transport

    private static void send(String url) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Cache-Control", "no-store");
            connection.getResponseCode();
        } catch (Throwable ignored) {
        } finally {
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

}
