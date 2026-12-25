package eg.train;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Iterator;
import java.util.UUID;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Anonymous usage counting. Nothing here identifies a person: no name, no number, no fixed
 * device id, and every request fails silently.
 *
 * Two sinks:
 * <ul>
 *   <li>GoatCounter — the counter the owner reads (opens, installs, model, governorate,
 *       searches, session length). The open event carries the version and Android level as
 *       {@code open/<versionName>-a<sdk>}.</li>
 *   <li>Firebase/GA4 measurement protocol — the same events as analytics events, queued
 *       offline and flushed on the next launch.</li>
 * </ul>
 */
final class Stats {

    private static final String COUNTER = "https://egtrain.goatcounter.com/count?";
    private static final String GA4_ENDPOINT = "https://www.google-analytics.com/mp/collect";
    private static final String GA4_APP_ID = "1:462647577309:android:8ec107f1b121ddaf65e934";
    private static final String GA4_SECRET = "8EKp8IWvQbudCUUhnqGGwA";
    private static final String PREFS = "egt_stats";
    private static final int QUEUE_MAX = 25;
    private static final int CONNECT_MS = 8000;
    private static final int READ_MS = 8000;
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
                    monthlyUser(context);
                    lookupGovernorate(context);
                    if (gov(context).length() > 0) deviceHit(context);
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    /** Firebase-side launch events (install_first once, then app_launch), and a queue flush. */
    static void firebase(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
                    if (!prefs.getBoolean("first", false)) {
                        prefs.edit().putBoolean("first", true).apply();
                        post(context, "install_first", null);
                    }
                    post(context, "app_launch", null);
                    flush(context);
                } catch (Throwable ignored) {
                }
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
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject params = new JSONObject();
                    params.put("from", from);
                    params.put("to", to);
                    post(context, "search", params);
                } catch (Throwable ignored) {
                }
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

    // ------------------------------------------------------------------ monthly person count

    /**
     * The device's own random id, made once and kept in the app's own storage. Not the Android
     * device id, not the advertising id, not derived from anything about the phone.
     */
    static String installId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        String id = prefs.getString("uid", "");
        if (id != null && id.length() > 0) return id;
        String created = UUID.randomUUID().toString();
        prefs.edit().putString("uid", created).apply();
        return created;
    }

    /** "2026-12": the month the person count is keyed by. */
    static String month() {
        return new java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US)
                .format(new java.util.Date());
    }

    /**
     * Counts this device once a month, as {@code /u/<token>}, and nothing else: no model, no
     * version, no place, no governorate. The token is the month's hash of the device's own random
     * id, so the same phone is a new value next month.
     */
    static void monthlyUser(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
                    String month = month();
                    if (month.equals(prefs.getString("uid_month", ""))) return;
                    String token = UserCount.token(installId(context), month);
                    if (token.length() == 0) return;
                    prefs.edit().putString("uid_month", month).apply();
                    send(COUNTER + "p=%2Fu%2F" + token + "&t=u");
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

    private static String clientId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        String id = prefs.getString("cid", "");
        if (id != null && id.length() > 0) return id;
        String created = UUID.randomUUID().toString().replace("-", "");
        prefs.edit().putString("cid", created).apply();
        return created;
    }

    private static String sessionId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        long now = System.currentTimeMillis();
        long last = prefs.getLong("sess_at", 0L);
        String session = prefs.getString("sess", "");
        SharedPreferences.Editor editor = prefs.edit();
        if (session == null || session.length() == 0 || now - last > 1800000L) {
            session = String.valueOf(now / 1000);
            editor.putString("sess", session);
        }
        editor.putLong("sess_at", now).apply();
        return session;
    }

    private static String versionName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static void post(Context context, String event, JSONObject extra) {
        try {
            JSONObject params = new JSONObject();
            String version = versionName(context);
            params.put("app_version", version);
            params.put("app_ver", version);
            params.put("android_version", Build.VERSION.RELEASE == null ? "" : Build.VERSION.RELEASE);
            params.put("device_model", Build.MODEL == null ? "" : Build.MODEL);
            String governorate = gov(context);
            if (governorate.length() > 0) params.put("gov", governorate);
            params.put("session_id", sessionId(context));
            params.put("engagement_time_msec", 100);
            if (extra != null) {
                Iterator<String> keys = extra.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    params.put(key, extra.get(key));
                }
            }
            JSONObject body = new JSONObject();
            body.put("name", event);
            body.put("params", params);
            JSONArray events = new JSONArray();
            events.put(body);
            JSONObject request = new JSONObject();
            // client_id and app_instance_id are a oneof in the measurement protocol: sending both
            // makes the whole payload invalid. client_id alone is what GA4 attributes a user to.
            request.put("client_id", clientId(context));
            request.put("events", events);
            String payload = request.toString();
            if (!deliver(payload)) queue(context, payload);
        } catch (Throwable ignored) {
        }
    }

    private static boolean deliver(String payload) {
        HttpURLConnection connection = null;
        try {
            String url = GA4_ENDPOINT + "?firebase_app_id=" + GA4_APP_ID + "&api_secret=" + GA4_SECRET;
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(CONNECT_MS);
            connection.setReadTimeout(READ_MS);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setUseCaches(false);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("User-Agent", USER_AGENT);
            byte[] bytes = payload.getBytes("UTF-8");
            connection.setFixedLengthStreamingMode(bytes.length);
            OutputStream out = connection.getOutputStream();
            out.write(bytes);
            out.close();
            int code = connection.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void queue(Context context, String payload) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
            String pending = prefs.getString("queue", "");
            if (pending.length() > 0) payload = pending + "\n" + payload;
            String[] lines = payload.split("\n");
            if (lines.length > QUEUE_MAX) {
                StringBuilder sb = new StringBuilder();
                for (int i = lines.length - QUEUE_MAX; i < lines.length; i++) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(lines[i]);
                }
                payload = sb.toString();
            }
            prefs.edit().putString("queue", payload).apply();
        } catch (Throwable ignored) {
        }
    }

    private static void flush(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
            String pending = prefs.getString("queue", "");
            if (pending == null || pending.length() == 0) return;
            StringBuilder keep = new StringBuilder();
            for (String line : pending.split("\n")) {
                if (line == null || line.length() == 0) continue;
                if (!deliver(line)) {
                    if (keep.length() > 0) keep.append('\n');
                    keep.append(line);
                }
            }
            prefs.edit().putString("queue", keep.toString()).apply();
        } catch (Throwable ignored) {
        }
    }
}
