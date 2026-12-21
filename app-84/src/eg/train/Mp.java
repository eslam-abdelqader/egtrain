package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class Mp {
    static final java.lang.String APP_ID = "1:462647577309:android:8ec107f1b121ddaf65e934";
    private static final int CONNECT_MS = 8000;
    private static final java.lang.String ENDPOINT = "https://www.google-analytics.com/mp/collect";
    private static final java.lang.String PREFS = "egt_stats";
    private static final int QUEUE_MAX = 25;
    private static final int READ_MS = 8000;
    static final java.lang.String SECRET = "LKmsrJwqQ6m4ef_7gQDgSQ";
    private static java.lang.String lastPair = "";

    private Mp() {
    }

    static java.lang.String clientId(android.content.Context context) {
        android.content.SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
        java.lang.String string = sharedPreferences.getString("cid", "");
        if (string != null && string.length() != 0) {
            return string;
        }
        java.lang.String uuid = java.util.UUID.randomUUID().toString();
        sharedPreferences.edit().putString("cid", uuid).apply();
        return uuid;
    }

    private static boolean deliver(java.lang.String str) {
        boolean z2 = false;
        java.net.HttpURLConnection httpURLConnection = null;
        try {
            java.net.HttpURLConnection httpURLConnection2 = (java.net.HttpURLConnection) new java.net.URL("https://www.google-analytics.com/mp/collect?firebase_app_id=1:462647577309:android:8ec107f1b121ddaf65e934&api_secret=LKmsrJwqQ6m4ef_7gQDgSQ").openConnection();
            try {
                httpURLConnection2.setConnectTimeout(8000);
                httpURLConnection2.setReadTimeout(8000);
                httpURLConnection2.setRequestMethod("POST");
                httpURLConnection2.setDoOutput(true);
                httpURLConnection2.setUseCaches(false);
                httpURLConnection2.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                httpURLConnection2.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
                byte[] bytes = str.getBytes("UTF-8");
                httpURLConnection2.setFixedLengthStreamingMode(bytes.length);
                java.io.OutputStream outputStream = httpURLConnection2.getOutputStream();
                outputStream.write(bytes);
                outputStream.close();
                int responseCode = httpURLConnection2.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    z2 = true;
                }
                httpURLConnection2.disconnect();
                return z2;
            } catch (java.lang.Throwable unused) {
                httpURLConnection = httpURLConnection2;
                if (httpURLConnection != null) {
                    httpURLConnection.disconnect();
                }
                return false;
            }
        } catch (java.lang.Throwable unused2) {
        }
        return false;
    }

    static void flush(android.content.Context context) {
        try {
            android.content.SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
            java.lang.String string = sharedPreferences.getString("queue", "");
            if (string != null && string.length() != 0) {
                java.lang.String[] split = string.split("\n");
                java.lang.StringBuilder sb = new java.lang.StringBuilder();
                for (java.lang.String str : split) {
                    if (str != null && str.length() != 0 && !deliver(str)) {
                        if (sb.length() > 0) {
                            sb.append('\n');
                        }
                        sb.append(str);
                    }
                }
                sharedPreferences.edit().putString("queue", sb.toString()).apply();
            }
        } catch (java.lang.Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void open(final android.content.Context context) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Mp.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    android.content.SharedPreferences sharedPreferences = context.getSharedPreferences(eg.train.Mp.PREFS, 0);
                    if (!sharedPreferences.getBoolean("first", false)) {
                        sharedPreferences.edit().putBoolean("first", true).apply();
                        eg.train.Mp.post(context, "install_first", null);
                    }
                    eg.train.Mp.post(context, "app_launch", null);
                    eg.train.Mp.flush(context);
                } catch (java.lang.Throwable unused) {
                }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void post(android.content.Context context, java.lang.String str, org.json.JSONObject jSONObject) {
        try {
            org.json.JSONObject jSONObject2 = new org.json.JSONObject();
            java.lang.String versionName = versionName(context);
            jSONObject2.put("app_version", versionName);
            jSONObject2.put("app_ver", versionName);
            java.lang.String str2 = android.os.Build.VERSION.RELEASE;
            java.lang.String str3 = "";
            if (str2 == null) {
                str2 = "";
            }
            jSONObject2.put("android_version", str2);
            java.lang.String str4 = android.os.Build.MODEL;
            if (str4 != null) {
                str3 = str4;
            }
            jSONObject2.put("device_model", str3);
            java.lang.String gov = eg.train.Analytics.gov(context);
            if (gov.length() > 0) {
                jSONObject2.put("gov", gov);
            }
            jSONObject2.put("session_id", sessionId(context));
            jSONObject2.put("engagement_time_msec", 100);
            if (jSONObject != null) {
                java.util.Iterator<java.lang.String> keys = jSONObject.keys();
                while (keys.hasNext()) {
                    java.lang.String next = keys.next();
                    jSONObject2.put(next, jSONObject.get(next));
                }
            }
            org.json.JSONObject jSONObject3 = new org.json.JSONObject();
            jSONObject3.put("name", str);
            jSONObject3.put("params", jSONObject2);
            org.json.JSONArray jSONArray = new org.json.JSONArray();
            jSONArray.put(jSONObject3);
            org.json.JSONObject jSONObject4 = new org.json.JSONObject();
            jSONObject4.put("client_id", clientId(context));
            jSONObject4.put("events", jSONArray);
            java.lang.String jSONObject5 = jSONObject4.toString();
            if (deliver(jSONObject5)) {
                return;
            }
            queue(context, jSONObject5);
        } catch (java.lang.Throwable unused) {
        }
    }

    private static void queue(android.content.Context context, java.lang.String str) {
        try {
            android.content.SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
            java.lang.String string = sharedPreferences.getString("queue", "");
            if (string.length() != 0) {
                str = string + "\n" + str;
            }
            java.lang.String[] split = str.split("\n");
            if (split.length > QUEUE_MAX) {
                java.lang.StringBuilder sb = new java.lang.StringBuilder();
                for (int length = split.length - QUEUE_MAX; length < split.length; length++) {
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(split[length]);
                }
                str = sb.toString();
            }
            sharedPreferences.edit().putString("queue", str).apply();
        } catch (java.lang.Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void search(final android.content.Context context, final java.lang.String str, final java.lang.String str2) {
        if (str == null || str2 == null || str.length() == 0 || str2.length() == 0) {
            return;
        }
        java.lang.String str3 = str + ">" + str2;
        if (str3.equals(lastPair)) {
            return;
        }
        lastPair = str3;
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Mp.2
            @Override // java.lang.Runnable
            public void run() {
                try {
                    org.json.JSONObject jSONObject = new org.json.JSONObject();
                    jSONObject.put("from", str);
                    jSONObject.put("to", str2);
                    eg.train.Mp.post(context, "search", jSONObject);
                } catch (java.lang.Throwable unused) {
                }
            }
        }).start();
    }

    private static java.lang.String sessionId(android.content.Context context) {
        android.content.SharedPreferences.Editor putString;
        android.content.SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
        long currentTimeMillis = java.lang.System.currentTimeMillis();
        long j2 = sharedPreferences.getLong("sess_at", 0L);
        java.lang.String string = sharedPreferences.getString("sess", "");
        if (string == null || string.length() == 0 || currentTimeMillis - j2 > 1800000) {
            string = java.lang.String.valueOf(currentTimeMillis / 1000);
            putString = sharedPreferences.edit().putString("sess", string);
        } else {
            putString = sharedPreferences.edit();
        }
        putString.putLong("sess_at", currentTimeMillis).apply();
        return string;
    }

    private static java.lang.String versionName(android.content.Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (java.lang.Throwable unused) {
            return "";
        }
    }
}
