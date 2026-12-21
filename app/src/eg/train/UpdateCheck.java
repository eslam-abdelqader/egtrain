package eg.train;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONObject;

/**
 * In-app updates without a store: read {@code version.json} from the repo, compare the
 * numeric versionCode with the installed one, and hand the APK URL and its SHA-256 to the
 * caller. Also parses the small rules the background job needs (broadcast messages).
 */
final class UpdateCheck {

    static final String VERSION_URL =
            "https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/version.json";

    private static final Pattern VERSION_CODE = Pattern.compile("\"versionCode\"\\s*:\\s*(\\d+)");

    private UpdateCheck() {
    }

    interface Listener {
        /** versionCode is -1 when the check failed. */
        void on(int versionCode, String versionName, String url, String sha256);
    }

    static void check(Context context, final Listener listener) {
        Http.get(VERSION_URL + "?t=" + System.currentTimeMillis(), new Http.Callback() {
            @Override
            public void done(int code, String body) {
                if (code != 200) {
                    listener.on(-1, null, null, null);
                    return;
                }
                try {
                    JSONObject json = new JSONObject(body);
                    listener.on(json.optInt("versionCode", -1), json.optString("versionName", ""),
                            json.optString("url", ""), json.optString("sha256", ""));
                } catch (Throwable bad) {
                    listener.on(-1, null, null, null);
                }
            }
        });
    }

    static int installedVersionCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (Exception ignored) {
            return 0;
        }
    }

    static int parseVersionCode(String text) {
        if (text == null) return -1;
        Matcher matcher = VERSION_CODE.matcher(text);
        if (!matcher.find()) return -1;
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (Throwable bad) {
            return -1;
        }
    }

    /** True when a build newer than both the installed and the already-notified one exists. */
    static boolean shouldNotify(int versionCode, int installed, int notified) {
        return versionCode > 0 && versionCode > installed && versionCode > notified;
    }

    /**
     * Parses a message expiry: "yyyy-MM-dd" (end of that day) or an ISO timestamp.
     * Returns 0 for "no expiry", -1 for an unreadable value.
     */
    static long parseExpires(String text) {
        if (text == null) return 0L;
        String value = text.trim();
        if (value.length() == 0) return 0L;
        try {
            if (value.length() == 10) {
                SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd");
                date.setTimeZone(TimeZone.getTimeZone("UTC"));
                date.setLenient(false);
                return date.parse(value).getTime() + 86400000L - 1;
            }
            String iso = value.replace(" ", "T");
            if (!iso.endsWith("Z")) iso = iso.concat("Z");
            SimpleDateFormat stamp = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
            stamp.setTimeZone(TimeZone.getTimeZone("UTC"));
            stamp.setLenient(false);
            return stamp.parse(iso).getTime();
        } catch (Throwable bad) {
            return -1L;
        }
    }

    /** A broadcast message is shown once, and only while it is not expired. */
    static boolean shouldShow(String id, long expiresAt, Set<String> shown, long now) {
        if (id == null || id.trim().length() == 0) return false;
        if (shown != null && shown.contains(id.trim())) return false;
        if (expiresAt < 0) return false;
        return expiresAt == 0 || expiresAt > now;
    }
}
