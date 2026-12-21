package eg.train;

/* loaded from: classes.dex */
public class UpdateJob extends android.app.job.JobService {
    static final java.lang.String CHANNEL = "updates";
    private static final int MAX_MESSAGES_PER_RUN = 3;
    static final java.lang.String MESSAGES_URL = "https://raw.githubusercontent.com/eslam-abdelqader/egtrain-notifications/refs/heads/main/messages.json";
    static final java.lang.String VERSION_URL = "https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/version.json";

    /* JADX INFO: Access modifiers changed from: private */
    public void checkMessages() {
        org.json.JSONArray optJSONArray;
        org.json.JSONArray jSONArray;
        java.lang.String str = get(MESSAGES_URL);
        if (str == null || (optJSONArray = parseMessages(str)) == null || optJSONArray.length() == 0) {
            return;
        }
        int i2 = 0;
        android.content.SharedPreferences sharedPreferences = getSharedPreferences("egt_upd", 0);
        java.util.HashSet hashSet = new java.util.HashSet(sharedPreferences.getStringSet("msg_shown", new java.util.HashSet()));
        long currentTimeMillis = java.lang.System.currentTimeMillis();
        int i3 = 0;
        while (i2 < optJSONArray.length() && i3 < 3) {
            org.json.JSONObject optJSONObject = optJSONArray.optJSONObject(i2);
            if (optJSONObject == null) {
                jSONArray = optJSONArray;
            } else {
                java.lang.String trim = optJSONObject.optString("id", "").trim();
                jSONArray = optJSONArray;
                if (eg.train.UpdateLogic.shouldShow(trim, eg.train.UpdateLogic.parseExpires(optJSONObject.optString("expires", "")), hashSet, currentTimeMillis)) {
                    java.lang.String optString = optJSONObject.optString("title", "EG.Train");
                    java.lang.String optString2 = optJSONObject.optString("body", "");
                    if (optString2.length() == 0) {
                        continue;
                    } else {
                        if (!notifyNow(trim.hashCode(), optString, optString2, optJSONObject.optString("url", ""))) {
                            return;
                        }
                        hashSet.add(trim);
                        i3++;
                    }
                } else {
                    continue;
                }
            }
            i2++;
            optJSONArray = jSONArray;
        }
        if (i3 > 0) {
            sharedPreferences.edit().putStringSet("msg_shown", hashSet).apply();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkVersion() {
        java.lang.String str = get(VERSION_URL);
        if (str == null) {
            return;
        }
        int parseVersionCode = eg.train.UpdateLogic.parseVersionCode(str);
        int i2 = installedVersionCode();
        android.content.SharedPreferences sharedPreferences = getSharedPreferences("egt_upd", 0);
        if (eg.train.UpdateLogic.shouldNotify(parseVersionCode, i2, sharedPreferences.getInt("notified", 0)) && notifyNow(7001, "EG.Train", "فيه تحديث جديد، افتح التطبيق وحدّثه", "")) {
            sharedPreferences.edit().putInt("notified", parseVersionCode).apply();
        }
    }

    private java.lang.String get(java.lang.String str) {
        java.net.HttpURLConnection httpURLConnection;
        try {
            httpURLConnection = (java.net.HttpURLConnection) new java.net.URL(str + "?t=" + java.lang.System.currentTimeMillis()).openConnection();
            try {
                httpURLConnection.setConnectTimeout(10000);
                httpURLConnection.setReadTimeout(10000);
                httpURLConnection.setUseCaches(false);
                if (httpURLConnection.getResponseCode() != 200) {
                    httpURLConnection.disconnect();
                    return null;
                }
                java.io.InputStream inputStream = httpURLConnection.getInputStream();
                java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream();
                byte[] bArr = new byte[2048];
                while (true) {
                    int read = inputStream.read(bArr);
                    if (read <= 0 || byteArrayOutputStream.size() >= 20000) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, read);
                }
                inputStream.close();
                java.lang.String byteArrayOutputStream2 = byteArrayOutputStream.toString("UTF-8");
                httpURLConnection.disconnect();
                return byteArrayOutputStream2;
            } catch (java.lang.Throwable unused) {
                if (httpURLConnection != null) {
                    httpURLConnection.disconnect();
                }
                return null;
            }
        } catch (java.lang.Throwable unused2) {
            httpURLConnection = null;
        }
        return null;
    }

    private boolean notifyNow(int i2, java.lang.String str, java.lang.String str2, java.lang.String str3) {
        android.app.Notification.Builder builder;
        android.content.Intent intent;
        boolean areNotificationsEnabled;
        android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService("notification");
        if (notificationManager == null) {
            return false;
        }
        int i3 = android.os.Build.VERSION.SDK_INT;
        if (i3 >= 24) {
            areNotificationsEnabled = notificationManager.areNotificationsEnabled();
            if (!areNotificationsEnabled) {
                return false;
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
        return true;
    }

    @Override // android.app.job.JobService
    public boolean onStartJob(final android.app.job.JobParameters jobParameters) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.UpdateJob.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    eg.train.UpdateJob.this.checkVersion();
                } catch (java.lang.Throwable unused) {
                }
                try {
                    eg.train.UpdateJob.this.checkMessages();
                } catch (java.lang.Throwable unused2) {
                }
                try {
                    eg.train.UpdateJob.this.jobFinished(jobParameters, false);
                } catch (java.lang.Throwable unused3) {
                }
            }
        }).start();
        return true;
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(android.app.job.JobParameters jobParameters) {
        return false;
    }

    private static org.json.JSONArray parseMessages(java.lang.String str) {
        try {
            return new org.json.JSONObject(str).optJSONArray("messages");
        } catch (java.lang.Throwable unused) {
            return null;
        }
    }

    private int installedVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (java.lang.Throwable unused) {
            return -1;
        }
    }
}
