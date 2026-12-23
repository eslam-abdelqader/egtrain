package eg.train;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Downloads the new APK straight into the app's own cache. Nothing is written to the phone's
 * Downloads folder and no browser is involved: the bytes come over HTTPS into
 * {@link ApkProvider#file(Context)}, the SHA-256 from version.json is checked against the
 * finished file, and only a matching file is handed to the phone's own package installer
 * through {@link ApkProvider}. A file that does not match is deleted and never offered.
 */
final class ApkInstall {

    private static final String MIME_APK = "application/vnd.android.package-archive";
    private static final String USER_AGENT = "EG.Train (Android)";
    private static final int CONNECT_MS = 15000;
    private static final int READ_MS = 20000;
    private static final long PROGRESS_EVERY_MS = 200L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean running;

    private ApkInstall() {
    }

    interface Callback {
        void progress(int percent, long done, long total);

        void done(boolean ok, String reason);
    }

    static boolean busy() {
        return running;
    }

    static void download(final Context context, final String url, final String sha, final Callback callback) {
        if (running || url == null || url.length() == 0) return;
        running = true;
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String why;
                try {
                    why = fetch(app, url, sha, callback);
                } catch (Throwable bad) {
                    why = "net";
                }
                finish(callback, why == null, why == null ? "" : why);
            }
        }).start();
    }

    /** Streams the APK into the cache; null when it arrived and matched, otherwise the reason. */
    private static String fetch(Context app, String url, String expected, Callback callback) {
        File dir = ApkProvider.dir(app);
        if (dir != null && !dir.exists() && !dir.mkdirs()) return "net";
        File target = ApkProvider.file(app);
        File part = new File(dir, ApkProvider.NAME + ".part");
        HttpURLConnection connection = null;
        InputStream in = null;
        OutputStream out = null;
        try {
            if (part.exists() && !part.delete()) return "net";
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(CONNECT_MS);
            connection.setReadTimeout(READ_MS);
            connection.setInstanceFollowRedirects(true);
            connection.setUseCaches(false);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept", "application/vnd.android.package-archive,*/*");
            connection.setRequestProperty("Cache-Control", "no-store");
            int code = connection.getResponseCode();
            if (code != 200) return "http" + code;
            long total = length(connection);
            in = connection.getInputStream();
            out = new FileOutputStream(part);
            byte[] buffer = new byte[65536];
            long done = 0;
            long last = 0;
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
                done += n;
                long now = System.currentTimeMillis();
                if (now - last >= PROGRESS_EVERY_MS) {
                    last = now;
                    callback.progress(total > 0 ? (int) ((done * 100) / total) : -1, done, total);
                }
            }
            out.flush();
            out.close();
            out = null;
            in.close();
            in = null;
            if (total > 0 && part.length() != total) return "size";
            String why = checkSha(part, expected);
            if (why != null) return why;
            if (target.exists() && !target.delete()) return "net";
            return part.renameTo(target) ? null : "net";
        } catch (Throwable bad) {
            return "net";
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
            if (connection != null) connection.disconnect();
            if (part.exists()) part.delete();
        }
    }

    /** Content-Length as a long; -1 when the server does not say. */
    private static long length(HttpURLConnection connection) {
        try {
            String header = connection.getHeaderField("Content-Length");
            if (header == null || header.length() == 0) return -1L;
            return Long.parseLong(header.trim());
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    /** Null when the file matches version.json, otherwise the reason it does not. */
    private static String checkSha(File file, String expected) {
        if (expected == null || expected.trim().length() == 0) return null;
        InputStream in = null;
        try {
            in = new FileInputStream(file);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) digest.update(buffer, 0, n);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format(Locale.US, "%02x", b));
            return hex.toString().equalsIgnoreCase(expected.trim()) ? null : "sha";
        } catch (Throwable t) {
            return "net";
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void finish(final Callback callback, final boolean ok, final String why) {
        running = false;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                callback.done(ok, why);
            }
        });
    }

    /** Opens the phone's install screen on the verified file; the user taps Install. */
    static boolean install(Context context) {
        if (context == null) return false;
        try {
            if (!ApkProvider.file(context).exists()) return false;
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(ApkProvider.uri(), MIME_APK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Throwable bad) {
            return false;
        }
    }

    /** Drops the downloaded update, for example when the user asks for a fresh copy. */
    static void clear(Context context) {
        try {
            File file = ApkProvider.file(context);
            if (file.exists()) file.delete();
        } catch (Throwable ignored) {
        }
    }
}
