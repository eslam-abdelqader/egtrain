package eg.train;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.File;

/**
 * Downloads the new APK and opens the phone's install screen on it.
 *
 * The download is verified against the SHA-256 from version.json before anything is offered
 * to the installer, and the previous download is deleted first so a stale file can never be
 * installed. The install screen is opened with ACTION_VIEW on a content:// URI, so this app
 * only hands the system a file; the system installs it and the user taps Install. Android
 * still needs REQUEST_INSTALL_PACKAGES for that hand-off to be accepted (AOSP InstallStart
 * aborts the request for targetSdk >= 26 without it), and it never installs anything silently.
 */
final class ApkInstall {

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
        final File out = ApkProvider.file(context);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File dir = out.getParentFile();
                    if (dir != null) {
                        File[] old = dir.listFiles();
                        if (old != null) {
                            for (File f : old) {
                                if (!f.equals(out)) f.delete();
                            }
                        }
                    }
                    if (out.exists()) out.delete();
                    final HttpFetch.Result result = HttpFetch.fetch(url, out, sha, new HttpFetch.Progress() {
                        @Override
                        public void on(final long done, final long total) {
                            MAIN.post(new Runnable() {
                                @Override
                                public void run() {
                                    callback.progress(total > 0 ? (int) ((done * 100) / total) : -1, done, total);
                                }
                            });
                        }
                    });
                    running = false;
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.done(result.ok, result.why);
                        }
                    });
                } catch (Throwable t) {
                    running = false;
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.done(false, "net");
                        }
                    });
                }
            }
        }).start();
    }

    /** Opens the phone's install screen for the downloaded file. */
    static boolean install(Context context) {
        Uri uri = ApkProvider.uri();
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
