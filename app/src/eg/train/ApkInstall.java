package eg.train;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Downloads the new APK into the phone's public Downloads folder and stops there.
 *
 * The transfer itself is done by the system DownloadManager: no storage permission, no
 * installer started by this app. The file lands exactly where a browser download would land,
 * the user taps it in Downloads, and the phone's own package installer does the rest. The
 * SHA-256 from version.json is checked against the finished file before the app says the
 * update is ready, and a file that does not match is removed.
 */
final class ApkInstall {

    static final String PREFS = "egt_upd";
    private static final String KEY_DOWNLOAD_ID = "dlid";
    private static final String MIME_APK = "application/vnd.android.package-archive";
    private static final int POLL_MS = 600;
    private static final int ERROR_FILE_ALREADY_EXISTS = 488;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean running;
    private static String savedName = "";

    private ApkInstall() {
    }

    interface Callback {
        void progress(int percent, long done, long total);

        void done(boolean ok, String reason);
    }

    static boolean busy() {
        return running;
    }

    /** File name as it appears in Downloads, e.g. {@code EG.Train-1.9.14.apk}. */
    static String savedName() {
        return savedName;
    }

    static void download(final Context context, final String url, final String sha, final Callback callback) {
        if (running || url == null || url.length() == 0) return;
        running = true;
        final Context app = context.getApplicationContext();
        final String name = "EG.Train-" + versionName(app) + ".apk";
        new Thread(new Runnable() {
            @Override
            public void run() {
                long id = enqueue(app, url, name);
                if (id == -1) id = enqueue(app, url, alternateName(name));
                final long downloadId = id;
                if (downloadId == -1) {
                    finish(callback, false, "net");
                    return;
                }
                poll(app, downloadId, name, sha, callback);
            }
        }).start();
    }

    private static long enqueue(Context app, String url, String name) {
        try {
            DownloadManager manager = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) return -1;
            SharedPreferences prefs = app.getSharedPreferences(PREFS, 0);
            long previous = prefs.getLong(KEY_DOWNLOAD_ID, -1);
            if (previous != -1) {
                try {
                    manager.remove(previous);
                } catch (Throwable ignored) {
                }
            }
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle("EG.Train " + versionName(app));
            request.setMimeType(MIME_APK);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);
            long id = manager.enqueue(request);
            prefs.edit().putLong(KEY_DOWNLOAD_ID, id).apply();
            return id;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Second try when the first file name is already taken in Downloads. */
    private static String alternateName(String name) {
        if (name.endsWith(".apk")) return name.substring(0, name.length() - 4) + "-2.apk";
        return name + "-2";
    }

    private static void poll(final Context app, final long id, final String name, final String sha,
                             final Callback callback) {
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                DownloadManager manager = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
                if (manager == null) {
                    finish(callback, false, "net");
                    return;
                }
                int status = -1;
                int reason = 0;
                long done = 0;
                long total = -1;
                Cursor cursor = null;
                try {
                    cursor = manager.query(new DownloadManager.Query().setFilterById(id));
                    if (cursor != null && cursor.moveToFirst()) {
                        status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        done = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (cursor != null) {
                        try {
                            cursor.close();
                        } catch (Throwable ignored) {
                        }
                    }
                }
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    String why = checkSha(manager, id, sha);
                    if (why == null && !copyToCache(manager, id, app)) why = "net";
                    if (why == null) {
                        savedName = name;
                        finish(callback, true, "");
                    } else {
                        try {
                            manager.remove(id);
                        } catch (Throwable ignored) {
                        }
                        finish(callback, false, why);
                    }
                    return;
                }
                if (status == DownloadManager.STATUS_FAILED) {
                    finish(callback, false, reason == ERROR_FILE_ALREADY_EXISTS ? "exists" : "net");
                    return;
                }
                callback.progress(total > 0 ? (int) ((done * 100) / total) : -1, done, total);
                MAIN.postDelayed(this, POLL_MS);
            }
        }, POLL_MS);
    }

    /** Null when the finished file matches version.json, otherwise the reason it does not. */
    private static String checkSha(DownloadManager manager, long id, String expected) {
        if (expected == null || expected.trim().length() == 0) return null;
        InputStream in = null;
        try {
            ParcelFileDescriptor descriptor = manager.openDownloadedFile(id);
            if (descriptor == null) return "net";
            in = new FileInputStream(descriptor.getFileDescriptor());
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

    /**
     * Copies the verified download into the app's cache so the provider can hand it to the
     * installer. The copy in Downloads stays where it is, as a file the user can always find.
     */
    private static boolean copyToCache(DownloadManager manager, long id, Context app) {
        InputStream in = null;
        OutputStream out = null;
        try {
            ParcelFileDescriptor descriptor = manager.openDownloadedFile(id);
            if (descriptor == null) return false;
            in = new FileInputStream(descriptor.getFileDescriptor());
            File target = ApkProvider.file(app);
            File dir = target.getParentFile();
            if (dir != null && !dir.exists()) dir.mkdirs();
            if (target.exists() && !target.delete()) return false;
            out = new FileOutputStream(target);
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            out.flush();
            return target.length() > 0;
        } catch (Throwable t) {
            return false;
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
        }
    }

    /** Opens the phone's install screen on the downloaded file; the user taps Install. */
    static boolean install(Context context) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(ApkProvider.uri(), "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Opens the phone's Downloads screen; the user taps the APK there. */
    static void openDownloads(Context context) {
        try {
            Intent intent = new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    private static String versionName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "update";
        }
    }
}
