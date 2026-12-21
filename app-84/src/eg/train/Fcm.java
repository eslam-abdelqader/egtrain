package eg.train;

/* loaded from: classes.dex */
public class Fcm extends com.google.firebase.messaging.FirebaseMessagingService {
    static final java.lang.String API_KEY = "AIzaSyAxKyr2CvRMBby9KOmLRBZdt5LvRf45W5M";
    static final java.lang.String APP_ID = "1:462647577309:android:8ec107f1b121ddaf65e934";
    static final java.lang.String CHANNEL = "updates";
    static final java.lang.String PROJECT_ID = "eg-train";
    static final java.lang.String SENDER_ID = "462647577309";
    static final java.lang.String TOPIC = "broadcast";

    static void init(android.content.Context context) {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).size() > 0) {
                return;
            }
            com.google.firebase.FirebaseApp.initializeApp(context, new com.google.firebase.FirebaseOptions.Builder().setApplicationId(APP_ID).setApiKey(API_KEY).setGcmSenderId(SENDER_ID).setProjectId(PROJECT_ID).build());
        } catch (java.lang.Throwable unused) {
        }
    }

    private void show(int i2, java.lang.String str, java.lang.String str2, java.lang.String str3) {
        android.app.Notification.Builder builder;
        android.content.Intent intent;
        boolean areNotificationsEnabled;
        android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService("notification");
        if (notificationManager == null) {
            return;
        }
        int i3 = android.os.Build.VERSION.SDK_INT;
        if (i3 >= 24) {
            areNotificationsEnabled = notificationManager.areNotificationsEnabled();
            if (!areNotificationsEnabled) {
                return;
            }
        }
        if (i3 >= 26) {
            notificationManager.createNotificationChannel(Notif.f());
            builder = Notif.d(this);
        } else {
            builder = new android.app.Notification.Builder(this);
        }
        if (str3 == null || !str3.startsWith("https://")) {
            intent = new android.content.Intent(this, (java.lang.Class<?>) eg.train.MainActivity.class);
            intent.setFlags(335544320);
        } else {
            intent = new android.content.Intent("android.intent.action.VIEW", android.net.Uri.parse(str3));
            intent.addFlags(268435456);
        }
        builder.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(str).setContentText(str2).setStyle(new android.app.Notification.BigTextStyle().bigText(str2)).setAutoCancel(true).setContentIntent(android.app.PendingIntent.getActivity(this, i2, intent, i3 >= 23 ? 201326592 : 134217728));
        notificationManager.notify(i2, builder.build());
    }

    public static void start(final android.content.Context context) {
        try {
            new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Fcm.1
                @Override // java.lang.Runnable
                public void run() {
                    eg.train.Fcm.init(context);
                    try {
                        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic(eg.train.Fcm.TOPIC);
                    } catch (java.lang.Throwable unused) {
                    }
                    try {
                        com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken();
                    } catch (java.lang.Throwable unused2) {
                    }
                }
            }).start();
        } catch (java.lang.Throwable unused) {
        }
    }

    @Override // com.google.firebase.messaging.FirebaseMessagingService
    public void onMessageReceived(com.google.firebase.messaging.RemoteMessage remoteMessage) {
        int i2;
        try {
            init(this);
        } catch (java.lang.Throwable unused) {
        }
        try {
            java.util.Map data = remoteMessage.getData();
            java.lang.String str = (java.lang.String) data.get("title");
            if (str == null || str.length() == 0) {
                str = "EG.Train";
            }
            java.lang.String str2 = (java.lang.String) data.get("body");
            if (str2 != null && str2.length() != 0) {
                java.lang.String str3 = (java.lang.String) data.get("id");
                if (str3 != null && str3.length() > 0) {
                    android.content.SharedPreferences sharedPreferences = getSharedPreferences("egt_upd", 0);
                    java.util.HashSet hashSet = new java.util.HashSet(sharedPreferences.getStringSet("fcm_shown", new java.util.HashSet()));
                    if (hashSet.contains(str3)) {
                        return;
                    }
                    hashSet.add(str3);
                    sharedPreferences.edit().putStringSet("fcm_shown", hashSet).apply();
                }
                if (str3 != null && str3.length() != 0) {
                    i2 = str3.hashCode();
                    show(i2, str, str2, (java.lang.String) data.get("url"));
                }
                i2 = 7002;
                show(i2, str, str2, (java.lang.String) data.get("url"));
            }
        } catch (java.lang.Throwable unused2) {
        }
    }

    @Override // com.google.firebase.messaging.FirebaseMessagingService
    public void onNewToken(java.lang.String str) {
        try {
            init(this);
        } catch (java.lang.Throwable unused) {
        }
        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic(TOPIC);
        } catch (java.lang.Throwable unused2) {
        }
    }
}
