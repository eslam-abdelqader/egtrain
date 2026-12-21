package eg.train;

/* loaded from: classes.dex */
abstract class Notif {
    public static /* synthetic */ android.app.NotificationChannel C(java.lang.String str) {
        return new android.app.NotificationChannel("fcm_fallback_notification_channel", str, 3);
    }

    public static /* synthetic */ android.app.Notification.Builder d(android.content.Context context) {
        return new android.app.Notification.Builder(context, "updates");
    }

    public static /* synthetic */ android.app.Notification.Builder e(android.content.Context context, java.lang.String str) {
        return new android.app.Notification.Builder(context, str);
    }

    public static /* synthetic */ android.app.NotificationChannel f() {
        return new android.app.NotificationChannel("updates", "التحديثات", 3);
    }

    public static /* synthetic */ android.app.NotificationChannel i(java.lang.String str) {
        return new android.app.NotificationChannel("com.google.android.gms.availability", str, 4);
    }

    public static /* bridge */ /* synthetic */ boolean z(android.graphics.drawable.Drawable drawable) {
        return drawable instanceof android.graphics.drawable.AdaptiveIconDrawable;
    }
}
