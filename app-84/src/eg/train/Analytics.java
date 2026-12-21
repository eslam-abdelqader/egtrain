package eg.train;

/* loaded from: classes.dex */
final class Analytics {
    private static final java.lang.String BASE = "https://egtrain.goatcounter.com/count?";
    private static java.lang.String lastPair = "";

    private Analytics() {
    }

    static java.lang.String bucket(long j2) {
        long j3 = j2 / 1000;
        return j3 < 15 ? "under15s" : j3 < 30 ? "15-30s" : j3 < 60 ? "30-60s" : j3 < 180 ? "1-3m" : j3 < 600 ? "3-10m" : j3 < 1800 ? "10-30m" : "30m+";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static java.lang.String enc(java.lang.String str) {
        try {
            return java.net.URLEncoder.encode(str.trim(), "UTF-8").replace("+", "%20");
        } catch (java.lang.Throwable unused) {
            return "unknown";
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void firebase(android.content.Context context) {
        eg.train.Mp.open(context);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String gov(android.content.Context context) {
        try {
            return context.getSharedPreferences("egt_stats", 0).getString("gov", "");
        } catch (java.lang.Throwable unused) {
            return "";
        }
    }

    static void lookupGov(final android.content.Context context) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Analytics.1
            @Override // java.lang.Runnable
            public void run() {
                java.net.HttpURLConnection httpURLConnection = null;
                try {
                    java.net.HttpURLConnection httpURLConnection2 = (java.net.HttpURLConnection) new java.net.URL("https://ipwho.is/").openConnection();
                    try {
                        httpURLConnection2.setConnectTimeout(2500);
                        httpURLConnection2.setReadTimeout(2500);
                        httpURLConnection2.setUseCaches(false);
                        httpURLConnection2.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
                        if (httpURLConnection2.getResponseCode() != 200) {
                            httpURLConnection2.disconnect();
                            return;
                        }
                        java.io.InputStream inputStream = httpURLConnection2.getInputStream();
                        java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream();
                        byte[] bArr = new byte[2048];
                        while (true) {
                            int read = inputStream.read(bArr);
                            if (read <= 0 || byteArrayOutputStream.size() >= 8000) {
                                break;
                            } else {
                                byteArrayOutputStream.write(bArr, 0, read);
                            }
                        }
                        inputStream.close();
                        org.json.JSONObject jSONObject = new org.json.JSONObject(byteArrayOutputStream.toString("UTF-8"));
                        if (!jSONObject.optBoolean("success", false)) {
                            httpURLConnection2.disconnect();
                            return;
                        }
                        java.lang.String trim = jSONObject.optString("region", "").trim();
                        if (trim.length() == 0) {
                            httpURLConnection2.disconnect();
                            return;
                        }
                        context.getSharedPreferences("egt_stats", 0).edit().putString("gov", trim).apply();
                        eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Fgov%2F" + eg.train.Analytics.slug(trim) + "&t=gov");
                        httpURLConnection2.disconnect();
                    } catch (java.lang.Throwable unused) {
                        httpURLConnection = httpURLConnection2;
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                    }
                } catch (java.lang.Throwable unused2) {
                }
            }
        }).start();
    }

    static java.lang.String model() {
        java.lang.String str = android.os.Build.MODEL;
        java.lang.String trim = str == null ? "unknown" : str.trim();
        return (trim.length() != 0 ? trim : "unknown").replaceAll("[^A-Za-z0-9._-]", "-");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void ping(final android.content.Context context) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Analytics.2
            @Override // java.lang.Runnable
            public void run() {
                try {
                    android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("egt_ui", 0);
                    boolean z2 = !sharedPreferences.getBoolean("seen", false);
                    if (z2) {
                        sharedPreferences.edit().putBoolean("seen", true).apply();
                    }
                    eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Fopen%2F" + eg.train.Analytics.tag(context) + "&t=open");
                    eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Fmodel%2F" + eg.train.Analytics.model() + "&t=model");
                    if (z2) {
                        eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Finstall&t=install&e=true");
                    }
                    eg.train.Analytics.lookupGov(context);
                } catch (java.lang.Throwable unused) {
                }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void search(android.content.Context context, final java.lang.String str, final java.lang.String str2) {
        if (str == null || str2 == null || str.length() == 0 || str2.length() == 0) {
            return;
        }
        java.lang.String str3 = str + ">" + str2;
        if (str3.equals(lastPair)) {
            return;
        }
        lastPair = str3;
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Analytics.3
            @Override // java.lang.Runnable
            public void run() {
                try {
                    eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Fsearch%2F" + eg.train.Analytics.enc(str) + "-" + eg.train.Analytics.enc(str2) + "&t=search");
                } catch (java.lang.Throwable unused) {
                }
            }
        }).start();
        eg.train.Mp.search(context, str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void send(java.lang.String str) {
        java.net.HttpURLConnection httpURLConnection = null;
        try {
            java.net.HttpURLConnection httpURLConnection2 = (java.net.HttpURLConnection) new java.net.URL(str).openConnection();
            try {
                httpURLConnection2.setConnectTimeout(6000);
                httpURLConnection2.setReadTimeout(6000);
                httpURLConnection2.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
                httpURLConnection2.setRequestProperty("Cache-Control", "no-store");
                httpURLConnection2.getResponseCode();
                httpURLConnection2.disconnect();
            } catch (java.lang.Throwable unused) {
                httpURLConnection = httpURLConnection2;
                if (httpURLConnection != null) {
                    httpURLConnection.disconnect();
                }
            }
        } catch (java.lang.Throwable unused2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void session(android.content.Context context, final long j2) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Analytics.4
            @Override // java.lang.Runnable
            public void run() {
                try {
                    eg.train.Analytics.send("https://egtrain.goatcounter.com/count?p=%2Fsession%2F" + eg.train.Analytics.bucket(j2) + "&t=session&e=true");
                } catch (java.lang.Throwable unused) {
                }
            }
        }).start();
    }

    static java.lang.String slug(java.lang.String str) {
        return str == null ? "" : str.trim().replaceAll("\\s+", "-").replaceAll("[^\\p{L}\\p{N}._-]", "");
    }

    static java.lang.String tag(android.content.Context context) {
        java.lang.String str;
        try {
            str = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (java.lang.Throwable unused) {
            str = "";
        }
        if (str == null || str.length() == 0) {
            str = "unknown";
        }
        return str.replace('/', '-') + "-a" + android.os.Build.VERSION.SDK_INT;
    }
}
