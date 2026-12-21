package eg.train;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The hourly background check: is there a new version, and did the owner send a message.
 *
 * Both are cheap: two small text files, read with a cache-busting timestamp. Nothing is
 * downloaded here; the notification only tells the user to open the app, which then runs the
 * normal in-app update.
 */
public class UpdateJob extends JobService {

    static final String MESSAGES_URL =
            "https://raw.githubusercontent.com/eslam-abdelqader/egtrain-notifications/refs/heads/main/messages.json";
    static final String VERSION_URL = UpdateCheck.VERSION_URL;

    private static final int MAX_MESSAGES_PER_RUN = 3;
    private static final int NOTIFICATION_UPDATE = 7001;

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    checkVersion();
                } catch (Throwable ignored) {
                }
                try {
                    checkMessages();
                } catch (Throwable ignored) {
                }
                try {
                    jobFinished(params, false);
                } catch (Throwable ignored) {
                }
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }

    private void checkVersion() {
        String body = get(VERSION_URL);
        if (body == null) return;
        int latest = UpdateCheck.parseVersionCode(body);
        SharedPreferences prefs = getSharedPreferences("egt_upd", 0);
        if (UpdateCheck.shouldNotify(latest, installedVersionCode(), prefs.getInt("notified", 0))
                && Notifs.post(this, NOTIFICATION_UPDATE, "EG.Train",
                "فيه تحديث جديد، افتح التطبيق وحدّثه", "")) {
            prefs.edit().putInt("notified", latest).apply();
        }
    }

    private void checkMessages() {
        String body = get(MESSAGES_URL);
        if (body == null) return;
        JSONArray messages;
        try {
            messages = new JSONObject(body).optJSONArray("messages");
        } catch (Throwable bad) {
            return;
        }
        if (messages == null || messages.length() == 0) return;
        SharedPreferences prefs = getSharedPreferences("egt_upd", 0);
        HashSet<String> shown = new HashSet<String>(prefs.getStringSet("msg_shown", new HashSet<String>()));
        long now = System.currentTimeMillis();
        int posted = 0;
        for (int i = 0; i < messages.length() && posted < MAX_MESSAGES_PER_RUN; i++) {
            JSONObject message = messages.optJSONObject(i);
            if (message == null) continue;
            String id = message.optString("id", "").trim();
            long expires = UpdateCheck.parseExpires(message.optString("expires", ""));
            if (!UpdateCheck.shouldShow(id, expires, shown, now)) continue;
            String title = message.optString("title", "EG.Train");
            String text = message.optString("body", "");
            if (text.length() == 0) continue;
            if (!Notifs.post(this, id.hashCode(), title, text, message.optString("url", ""))) return;
            shown.add(id);
            posted++;
        }
        if (posted > 0) prefs.edit().putStringSet("msg_shown", shown).apply();
    }

    private int installedVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    /** Small GET with a cache-busting timestamp; null on any failure. */
    private String get(String url) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url + "?t=" + System.currentTimeMillis()).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setUseCaches(false);
            if (connection.getResponseCode() != 200) return null;
            InputStream in = connection.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[2048];
            int n;
            while ((n = in.read(buffer)) > 0 && out.size() < 20000) out.write(buffer, 0, n);
            in.close();
            return out.toString("UTF-8");
        } catch (Throwable ignored) {
            return null;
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
