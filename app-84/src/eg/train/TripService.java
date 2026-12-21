package eg.train;

/* loaded from: classes.dex */
public class TripService extends android.app.Service {
    static final java.lang.String ACTION_START = "eg.train.TRIP_START";
    static final java.lang.String ACTION_STOP = "eg.train.TRIP_STOP";
    static final java.lang.String CH_ALERT = "trip_alert";
    static final java.lang.String CH_RUN = "trip_run";
    static final int ID_ALERT = 8102;
    static final int ID_RUN = 8101;
    static final java.lang.String PREFS = "egt_trip";
    private android.location.LocationManager lm;
    private android.os.PowerManager.WakeLock wl;
    private java.lang.String destName = "";
    private java.lang.String[] names = new java.lang.String[0];
    private double[] lat = new double[0];
    private double[] lon = new double[0];
    private boolean destApprox = false;
    private boolean warned = false;
    private boolean arrived = false;
    private int bestIdx = 0;
    private double spd = 0.0d;

    /* renamed from: h, reason: collision with root package name */
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    private final android.location.LocationListener ll = new android.location.LocationListener() { // from class: eg.train.TripService.1
        @Override // android.location.LocationListener
        public void onLocationChanged(android.location.Location location) {
            try {
                eg.train.TripService.this.onFix(location);
            } catch (java.lang.Throwable unused) {
            }
        }

        @Override // android.location.LocationListener
        public void onProviderDisabled(java.lang.String str) {
        }

        @Override // android.location.LocationListener
        public void onProviderEnabled(java.lang.String str) {
        }

        @Override // android.location.LocationListener
        public void onStatusChanged(java.lang.String str, int i2, android.os.Bundle bundle) {
        }
    };

    private void alert(java.lang.String str, java.lang.String str2, boolean z2) {
        android.app.Notification.Builder builder;
        try {
            android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService("notification");
            if (notificationManager != null) {
                int i2 = android.os.Build.VERSION.SDK_INT;
                if (i2 >= 26) {
                    builder = eg.train.a.a(this);
                } else {
                    builder = new android.app.Notification.Builder(this);
                }
                builder.setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(str).setContentText(str2).setStyle(new android.app.Notification.BigTextStyle().bigText(str2)).setAutoCancel(true).setContentIntent(open());
                if (i2 < 26) {
                    builder.setPriority(2).setDefaults(-1);
                }
                builder.setCategory("alarm");
                notificationManager.notify(ID_ALERT, builder.build());
            }
        } catch (java.lang.Throwable unused) {
        }
        try {
            android.os.Vibrator vibrator = (android.os.Vibrator) getSystemService("vibrator");
            if (vibrator != null) {
                vibrator.vibrate(z2 ? new long[]{0, 900, 400, 900, 400, 1200} : new long[]{0, 700, 300, 700}, -1);
            }
        } catch (java.lang.Throwable unused2) {
        }
    }

    private void channels() {
        android.app.NotificationManager notificationManager;
        if (android.os.Build.VERSION.SDK_INT >= 26 && (notificationManager = (android.app.NotificationManager) getSystemService("notification")) != null) {
            notificationManager.createNotificationChannel(eg.train.a.b());
            android.app.NotificationChannel h2 = eg.train.a.h();
            h2.enableVibration(true);
            h2.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 900});
            notificationManager.createNotificationChannel(h2);
        }
    }

    private static double dist(double d2, double d3, double d4, double d5) {
        double radians = java.lang.Math.toRadians(d2);
        double radians2 = java.lang.Math.toRadians(d4);
        double radians3 = java.lang.Math.toRadians(d5 - d3);
        double d6 = (radians2 - radians) / 2.0d;
        double d7 = radians3 / 2.0d;
        return java.lang.Math.asin(java.lang.Math.sqrt((java.lang.Math.sin(d7) * java.lang.Math.sin(d7) * java.lang.Math.cos(radians2) * java.lang.Math.cos(radians)) + (java.lang.Math.sin(d6) * java.lang.Math.sin(d6)))) * 1.2742E7d;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finish(boolean z2) {
        try {
            android.location.LocationManager locationManager = this.lm;
            if (locationManager != null) {
                locationManager.removeUpdates(this.ll);
            }
        } catch (java.lang.Throwable unused) {
        }
        try {
            android.os.PowerManager.WakeLock wakeLock = this.wl;
            if (wakeLock != null && wakeLock.isHeld()) {
                this.wl.release();
            }
        } catch (java.lang.Throwable unused2) {
        }
        this.wl = null;
        this.h.removeCallbacksAndMessages(null);
        getSharedPreferences(PREFS, 0).edit().putBoolean("active", false).putString("stage", z2 ? "arrived" : "stopped").putLong("ts", java.lang.System.currentTimeMillis()).apply();
        try {
            stopForeground(true);
        } catch (java.lang.Throwable unused3) {
        }
        stopSelf();
    }

    private static java.lang.String fmt(double d2) {
        java.lang.StringBuilder sb;
        java.lang.String str;
        if (d2 >= 1000.0d) {
            sb = new java.lang.StringBuilder();
            sb.append(java.lang.Math.round(d2 / 100.0d) / 10.0d);
            str = " كم";
        } else {
            sb = new java.lang.StringBuilder();
            sb.append(java.lang.Math.round(d2 / 50.0d) * 50);
            str = " متر";
        }
        sb.append(str);
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onFix(android.location.Location location) {
        double d2;
        if (this.arrived || this.names.length == 0) {
            return;
        }
        if (!location.hasAccuracy() || location.getAccuracy() <= 400.0f) {
            int length = this.names.length - 1;
            double dist = dist(location.getLatitude(), location.getLongitude(), this.lat[length], this.lon[length]);
            int i2 = this.bestIdx;
            double d3 = Double.MAX_VALUE;
            int i3 = i2;
            while (i2 < this.names.length) {
                double dist2 = dist(location.getLatitude(), location.getLongitude(), this.lat[i2], this.lon[i2]);
                if (dist2 < d3) {
                    i3 = i2;
                    d3 = dist2;
                }
                i2++;
            }
            if (d3 < 2500.0d) {
                this.bestIdx = i3;
            }
            if (location.hasSpeed() && location.getSpeed() > 1.0f) {
                double d4 = this.spd;
                this.spd = d4 <= 0.0d ? location.getSpeed() : (d4 * 0.7d) + (location.getSpeed() * 0.3d);
            }
            int max = java.lang.Math.max(0, length - this.bestIdx);
            int i4 = this.bestIdx;
            java.lang.String str = "";
            java.lang.String str2 = i4 > 0 ? "بين " + this.names[java.lang.Math.max(0, this.bestIdx - 1)] + " و" + this.names[java.lang.Math.min(length, this.bestIdx)] : "";
            int min = java.lang.Math.min(length, this.bestIdx);
            double dist3 = dist(location.getLatitude(), location.getLongitude(), this.lat[min], this.lon[min]);
            for (int i5 = this.bestIdx + 1; i5 <= length; i5++) {
                double[] dArr = this.lat;
                int i6 = i5 - 1;
                double d5 = dArr[i6];
                double[] dArr2 = this.lon;
                dist3 += dist(d5, dArr2[i6], dArr[i5], dArr2[i5]);
            }
            double d6 = this.spd;
            long round = d6 > 2.0d ? java.lang.Math.round((dist3 / d6) / 60.0d) : -1L;
            if (dist <= (this.destApprox ? 1300.0d : 800.0d)) {
                this.arrived = true;
                alert("وصلت " + this.destName, "انت وصلت " + this.destName + ". جهز نفسك وانزل.", true);
                save(true, (long) dist, "arrived", "", "", 0, -1L);
                this.h.postDelayed(new java.lang.Runnable() { // from class: eg.train.TripService.3
                    @Override // java.lang.Runnable
                    public void run() {
                        eg.train.TripService.this.finish(true);
                    }
                }, 25000L);
                return;
            }
            if (this.names.length >= 2) {
                int i7 = length - 1;
                d2 = dist(location.getLatitude(), location.getLongitude(), this.lat[i7], this.lon[i7]);
            } else {
                d2 = 1.0E9d;
            }
            java.lang.String[] strArr = this.names;
            boolean z2 = strArr.length >= 2 && (d2 <= 1500.0d || this.bestIdx >= length);
            if (!this.warned && (z2 || dist <= 1800.0d)) {
                this.warned = true;
                java.lang.String str3 = strArr.length >= 2 ? strArr[length - 1] : "";
                java.lang.String str4 = "فاضل محطة على " + this.destName;
                java.lang.StringBuilder sb = new java.lang.StringBuilder("المحطة الجاية قبل ");
                sb.append(this.destName);
                if (str3.length() > 0) {
                    str = " هي ".concat(str3);
                }
                sb.append(str);
                sb.append(". استعد للنزول.");
                alert(str4, sb.toString(), false);
            }
            java.lang.String str5 = this.warned ? "warned" : "go";
            int i8 = this.bestIdx;
            save(true, (long) dist, str5, i8 + 1 <= length ? this.names[java.lang.Math.min(length, i8 + 1)] : this.destName, str2, max, round);
            try {
                android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService("notification");
                if (notificationManager != null) {
                    notificationManager.notify(ID_RUN, running(this.destName + " - فاضل " + fmt(dist)));
                }
            } catch (java.lang.Throwable unused) {
            }
        }
    }

    private android.app.PendingIntent open() {
        android.content.Intent intent = new android.content.Intent(this, (java.lang.Class<?>) eg.train.MainActivity.class);
        intent.addFlags(603979776);
        return android.app.PendingIntent.getActivity(this, 0, intent, android.os.Build.VERSION.SDK_INT >= 23 ? 67108864 : 0);
    }

    private android.app.Notification running(java.lang.String str) {
        int i2 = android.os.Build.VERSION.SDK_INT;
        android.app.Notification.Builder g2 = i2 >= 26 ? eg.train.a.g(this) : new android.app.Notification.Builder(this);
        android.content.Intent intent = new android.content.Intent(this, (java.lang.Class<?>) eg.train.TripService.class);
        intent.setAction(ACTION_STOP);
        android.app.PendingIntent service = android.app.PendingIntent.getService(this, 1, intent, i2 >= 23 ? 67108864 : 0);
        g2.setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("EG.Train - رحلتك").setContentText(str).setOngoing(true).setContentIntent(open());
        if (i2 >= 23) {
            g2.addAction(new android.app.Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "وقف", service).build());
        }
        return g2.build();
    }

    private void save(boolean z2, long j2, java.lang.String str, java.lang.String str2, java.lang.String str3, int i2, long j3) {
        getSharedPreferences(PREFS, 0).edit().putBoolean("active", z2).putString("dest", this.destName).putLong("dist", j2).putString("stage", str).putString("next", str2).putString("between", str3).putLong("left", i2).putLong("eta", j3).putLong("ts", java.lang.System.currentTimeMillis()).apply();
    }

    @Override // android.app.Service
    public android.os.IBinder onBind(android.content.Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        try {
            android.location.LocationManager locationManager = this.lm;
            if (locationManager != null) {
                locationManager.removeUpdates(this.ll);
            }
        } catch (java.lang.Throwable unused) {
        }
        try {
            android.os.PowerManager.WakeLock wakeLock = this.wl;
            if (wakeLock != null && wakeLock.isHeld()) {
                this.wl.release();
            }
        } catch (java.lang.Throwable unused2) {
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public int onStartCommand(android.content.Intent intent, int i2, int i3) {
        boolean z2;
        boolean z3;
        if (intent != null) {
            if (!ACTION_STOP.equals(intent.getAction())) {
                boolean z4 = true;
                try {
                org.json.JSONObject jSONObject = new org.json.JSONObject(intent.getStringExtra("trip"));
                this.destName = jSONObject.optString("dest", "");
                org.json.JSONArray jSONArray = jSONObject.getJSONArray("stops");
                int length = jSONArray.length();
                this.names = new java.lang.String[length];
                this.lat = new double[length];
                this.lon = new double[length];
                for (int i4 = 0; i4 < length; i4++) {
                    org.json.JSONObject jSONObject2 = jSONArray.getJSONObject(i4);
                    this.names[i4] = jSONObject2.optString("n", "");
                    this.lat[i4] = jSONObject2.getDouble("lat");
                    this.lon[i4] = jSONObject2.getDouble("lon");
                }
                this.destApprox = jSONArray.getJSONObject(length - 1).optInt("a", 0) == 1;
                } catch (java.lang.Throwable unused) {
                    finish(false);
                    return 2;
                }
                this.warned = false;
                this.arrived = false;
                this.bestIdx = 0;
                channels();
                android.app.Notification running = running("بتتبع رحلتك لحد " + this.destName);
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    startForeground(8101, running, 8);
                } else {
                    startForeground(ID_RUN, running);
                }
                android.os.PowerManager powerManager = (android.os.PowerManager) getSystemService("power");
                if (powerManager != null && this.wl == null) {
                    android.os.PowerManager.WakeLock newWakeLock = powerManager.newWakeLock(1, "egtrain:trip");
                    this.wl = newWakeLock;
                    newWakeLock.acquire(28800000L);
                }
                android.location.LocationManager locationManager = (android.location.LocationManager) getSystemService("location");
                this.lm = locationManager;
                try {
                    locationManager.removeUpdates(this.ll);
                } catch (java.lang.Throwable unused2) {
                }
                try {
                    if (this.lm.isProviderEnabled("gps")) {
                        this.lm.requestLocationUpdates("gps", 2000L, 0.0f, this.ll, android.os.Looper.getMainLooper());
                        z2 = true;
                    } else {
                        z2 = false;
                    }
                    try {
                        if (this.lm.isProviderEnabled("network")) {
                            this.lm.requestLocationUpdates("network", 5000L, 0.0f, this.ll, android.os.Looper.getMainLooper());
                        } else {
                            z4 = z2;
                        }
                        z3 = z4;
                    } catch (java.lang.SecurityException unused3) {
                        z3 = z2;
                    }
                    save(true, -1L, "wait", "", "", 0, -1L);
                    if (!z3) {
                        save(true, -1L, "nogps", "", "", 0, -1L);
                    }
                    this.h.removeCallbacksAndMessages(null);
                    this.h.postDelayed(new java.lang.Runnable() { // from class: eg.train.TripService.2
                        @Override // java.lang.Runnable
                        public void run() {
                            eg.train.TripService.this.finish(false);
                        }
                    }, 28800000L);
                    return 2;
                } catch (java.lang.SecurityException unused4) {
                    finish(false);
                    return 2;
                }
            }
        }
        finish(false);
        return 2;
    }
}
