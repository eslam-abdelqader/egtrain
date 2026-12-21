package eg.train;

import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

/**
 * Notification channels and the one place that posts them.
 *
 * Three channels: "updates" for app updates and messages from the owner, "trip_run" for the
 * ongoing trip notification, "trip_alert" for the station alerts (alarm importance, with a
 * vibration pattern, because it has to wake a rider with the phone in a pocket).
 */
final class Notifs {

    static final String CHANNEL_UPDATES = "updates";
    static final String CHANNEL_TRIP_RUN = "trip_run";
    static final String CHANNEL_TRIP_ALERT = "trip_alert";

    private Notifs() {
    }

    static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_UPDATES, "التحديثات",
                NotificationManager.IMPORTANCE_DEFAULT));
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_TRIP_RUN, "تتبع الرحلة",
                NotificationManager.IMPORTANCE_LOW));
        NotificationChannel alerts = new NotificationChannel(CHANNEL_TRIP_ALERT, "تنبيه المحطة",
                NotificationManager.IMPORTANCE_HIGH);
        alerts.enableVibration(true);
        alerts.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 900});
        manager.createNotificationChannel(alerts);
    }

    /** Whether the user has notifications on for the app at all. */
    static boolean allowed(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                return manager == null || manager.areNotificationsEnabled();
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    static Notification.Builder builder(Context context, String channel) {
        return Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, channel)
                : new Notification.Builder(context);
    }

    /**
     * Posts an update or message notification. An https url opens in the browser, anything
     * else opens the app.
     */
    static boolean post(Context context, int id, String title, String body, String url) {
        if (!allowed(context)) return false;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return false;
        ensureChannels(context);
        Notification.Builder builder = builder(context, CHANNEL_UPDATES);
        builder.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(open(context, url, id));
        manager.notify(id, builder.build());
        return true;
    }


    /** "Update ready" notification; tapping it re-opens the install screen on the APK. */
    static boolean postUpdateReady(Context context, int id, String title, String body) {
        if (!allowed(context)) return false;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return false;
        ensureChannels(context);
        Notification.Builder builder = builder(context, CHANNEL_UPDATES);
        builder.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(install(context, id));
        manager.notify(id, builder.build());
        return true;
    }

    /** PendingIntent that opens the phone's install screen on the downloaded update. */
    static PendingIntent install(Context context, int requestCode) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(ApkProvider.uri(), "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        return PendingIntent.getActivity(context, requestCode, intent, flags);
    }

    /** PendingIntent back into the app, or to a link the owner sent. */
    static PendingIntent open(Context context, String url, int requestCode) {
        Intent intent;
        if (url != null && url.startsWith("https://")) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        } else {
            intent = new Intent(context, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        return PendingIntent.getActivity(context, requestCode, intent, flags);
    }
}
