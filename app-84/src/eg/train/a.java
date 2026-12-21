package eg.train;

/* loaded from: classes.dex */
public abstract /* synthetic */ class a {
    public static /* synthetic */ android.app.Notification.Builder a(android.content.Context context) {
        return new android.app.Notification.Builder(context, "trip_alert");
    }

    public static /* synthetic */ android.app.NotificationChannel b() {
        return new android.app.NotificationChannel("trip_run", "تتبع الرحلة", 2);
    }

    public static /* synthetic */ android.app.Notification.Builder g(android.content.Context context) {
        return new android.app.Notification.Builder(context, "trip_run");
    }

    public static /* synthetic */ android.app.NotificationChannel h() {
        return new android.app.NotificationChannel("trip_alert", "تنبيه المحطة", 4);
    }
}
