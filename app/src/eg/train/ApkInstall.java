package eg.train;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.File;

/**
 * Downloads the new APK and starts the installer.
 *
 * The download is verified against the SHA-256 from version.json before anything is offered
 * to the installer, and the previous download is deleted first so a stale file can never be
 * installed. Installation always needs one tap from the user; Android does not allow an app
 * to silently replace itself, and this app does not try to work around that.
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

    /** True when the app may start the installer at all (the user granted it once). */
    static boolean canInstall(Context context) {
        if (Build.VERSION.SDK_INT < 26) return true;
        try {
            return context.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable ignored) {
            return true;
        }
    }

    /** Opens the system installer for the downloaded file. */
    static void install(Context context) {
        Uri uri = ApkProvider.uri();
        try {
            Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true);
            context.startActivity(intent);
        } catch (Throwable ignored) {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, "application/vnd.android.package-archive");
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(view);
        }
    }
}
