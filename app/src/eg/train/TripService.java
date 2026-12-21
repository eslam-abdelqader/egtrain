package eg.train;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Follows the rider's GPS and alerts one station before the destination, then on arrival.
 *
 * Runs as a foreground service with a partial wake lock so the alert still fires with the
 * screen off and the phone in a pocket. The trip's station chain comes from the app (only
 * stations that have coordinates), and the destination is the last one.
 *
 * Position logic: the closest station ahead of the last known one becomes "here"; the alert
 * fires when the destination is within 1.3 km (approximate coordinate) or 800 m (surveyed),
 * or when the next-to-last station is within 1.5 km. Speed is smoothed so the ETA does not
 * jump around; below 2 m/s no ETA is shown rather than a made-up one.
 */
public class TripService extends Service {

    static final String ACTION_START = "eg.train.TRIP_START";
    static final String ACTION_STOP = "eg.train.TRIP_STOP";
    static final String PREFS = "egt_trip";
    private static final int ID_RUN = 8101;
    private static final int ID_ALERT = 8102;
    private static final long MAX_RUN_MS = 8L * 3600L * 1000L;

    private LocationManager locations;
    private PowerManager.WakeLock wakeLock;

    private String destination = "";
    private String[] names = new String[0];
    private double[] lats = new double[0];
    private double[] lons = new double[0];
    private boolean approximateDestination;
    private boolean warned;
    private boolean arrived;
    private int bestIndex;
    private double speed;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            try {
                onFix(location);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onProviderDisabled(String provider) {
        }

        @Override
        public void onProviderEnabled(String provider) {
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && !ACTION_STOP.equals(intent.getAction())) {
            try {
                JSONObject trip = new JSONObject(intent.getStringExtra("trip"));
                destination = trip.optString("dest", "");
                JSONArray stops = trip.getJSONArray("stops");
                int count = stops.length();
                names = new String[count];
                lats = new double[count];
                lons = new double[count];
                for (int i = 0; i < count; i++) {
                    JSONObject stop = stops.getJSONObject(i);
                    names[i] = stop.optString("n", "");
                    lats[i] = stop.getDouble("lat");
                    lons[i] = stop.getDouble("lon");
                }
                approximateDestination = stops.getJSONObject(count - 1).optInt("a", 0) == 1;
            } catch (Throwable bad) {
                finish(false);
                return START_NOT_STICKY;
            }
            warned = false;
            arrived = false;
            bestIndex = 0;
            Notifs.ensureChannels(this);
            Notification running = runningNotification("بتتبع رحلتك لحد " + destination);
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                startForeground(ID_RUN, running, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                startForeground(ID_RUN, running);
            }
            PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
            if (power != null && wakeLock == null) {
                wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "egtrain:trip");
                wakeLock.acquire(MAX_RUN_MS);
            }
            locations = (LocationManager) getSystemService(LOCATION_SERVICE);
            try {
                locations.removeUpdates(listener);
            } catch (Throwable ignored) {
            }
            try {
                boolean listening = false;
                if (locations.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 0f, listener, Looper.getMainLooper());
                    listening = true;
                }
                if (locations.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locations.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 0f, listener, Looper.getMainLooper());
                }
                save(true, -1L, listening ? "wait" : "nogps", "", "", 0, -1L);
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        finish(false);
                    }
                }, MAX_RUN_MS);
                return START_NOT_STICKY;
            } catch (SecurityException denied) {
                finish(false);
                return START_NOT_STICKY;
            }
        }
        finish(false);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        releaseLocation();
        super.onDestroy();
    }

    private void releaseLocation() {
        try {
            if (locations != null) locations.removeUpdates(listener);
        } catch (Throwable ignored) {
        }
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Throwable ignored) {
        }
    }

    private void finish(boolean arrivedAtDestination) {
        releaseLocation();
        wakeLock = null;
        handler.removeCallbacksAndMessages(null);
        getSharedPreferences(PREFS, 0).edit()
                .putBoolean("active", false)
                .putString("stage", arrivedAtDestination ? "arrived" : "stopped")
                .putLong("ts", System.currentTimeMillis())
                .apply();
        try {
            stopForeground(true);
        } catch (Throwable ignored) {
        }
        stopSelf();
    }

    private static double distance(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = (phi2 - phi1) / 2d;
        double dLambda = Math.toRadians(lon2 - lon1) / 2d;
        return Math.asin(Math.sqrt(Math.sin(dLambda) * Math.sin(dLambda) * Math.cos(phi2) * Math.cos(phi1)
                + Math.sin(dPhi) * Math.sin(dPhi))) * 1.2742E7d;
    }

    private void onFix(Location fix) {
        if (arrived || names.length == 0) return;
        if (fix.hasAccuracy() && fix.getAccuracy() > 400f) return;

        int last = names.length - 1;
        double toDestination = distance(fix.getLatitude(), fix.getLongitude(), lats[last], lons[last]);

        double nearest = Double.MAX_VALUE;
        int index = bestIndex;
        for (int i = bestIndex; i < names.length; i++) {
            double d = distance(fix.getLatitude(), fix.getLongitude(), lats[i], lons[i]);
            if (d < nearest) {
                index = i;
                nearest = d;
            }
        }
        if (nearest < 2500d) bestIndex = index;

        if (fix.hasSpeed() && fix.getSpeed() > 1f) {
            speed = speed <= 0d ? fix.getSpeed() : (speed * 0.7d) + (fix.getSpeed() * 0.3d);
        }

        int stationsLeft = Math.max(0, last - bestIndex);
        String between = bestIndex > 0
                ? "بين " + names[Math.max(0, bestIndex - 1)] + " و" + names[Math.min(last, bestIndex)]
                : "";

        double remaining = distance(fix.getLatitude(), fix.getLongitude(),
                lats[Math.min(last, bestIndex)], lons[Math.min(last, bestIndex)]);
        for (int i = bestIndex + 1; i <= last; i++) {
            remaining += distance(lats[i - 1], lons[i - 1], lats[i], lons[i]);
        }
        long eta = speed > 2d ? Math.round((remaining / speed) / 60d) : -1L;

        if (toDestination <= (approximateDestination ? 1300d : 800d)) {
            arrived = true;
            alert("وصلت " + destination, "انت وصلت " + destination + ". جهز نفسك وانزل.", true);
            save(true, (long) toDestination, "arrived", "", "", 0, -1L);
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    finish(true);
                }
            }, 25000L);
            return;
        }

        double toNextToLast = names.length >= 2
                ? distance(fix.getLatitude(), fix.getLongitude(), lats[last - 1], lons[last - 1])
                : 1.0E9d;
        boolean atTheStopBefore = names.length >= 2 && (toNextToLast <= 1500d || bestIndex >= last);
        if (!warned && (atTheStopBefore || toDestination <= 1800d)) {
            warned = true;
            String nextStation = names.length >= 2 ? names[last - 1] : "";
            String body = "المحطة الجاية قبل " + destination
                    + (nextStation.length() > 0 ? " هي " + nextStation : "")
                    + ". استعد للنزول.";
            alert("فاضل محطة على " + destination, body, false);
        }

        save(true, (long) toDestination, warned ? "warned" : "go",
                bestIndex + 1 <= last ? names[Math.min(last, bestIndex + 1)] : destination,
                between, stationsLeft, eta);
        try {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.notify(ID_RUN, runningNotification(destination + " - فاضل " + fmt(toDestination)));
            }
        } catch (Throwable ignored) {
        }
    }

    private void alert(String title, String body, boolean arrival) {
        try {
            Notification.Builder builder = Notifs.builder(this, Notifs.CHANNEL_TRIP_ALERT);
            builder.setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setContentIntent(openApp());
            if (android.os.Build.VERSION.SDK_INT < 26) builder.setPriority(Notification.PRIORITY_HIGH).setDefaults(-1);
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.notify(ID_ALERT, builder.build());
        } catch (Throwable ignored) {
        }
        try {
            Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null) {
                vibrator.vibrate(arrival ? new long[]{0, 900, 400, 900, 400, 1200} : new long[]{0, 700, 300, 700}, -1);
            }
        } catch (Throwable ignored) {
        }
    }

    private Notification runningNotification(String text) {
        Notification.Builder builder = Notifs.builder(this, Notifs.CHANNEL_TRIP_RUN);
        Intent stop = new Intent(this, TripService.class);
        stop.setAction(ACTION_STOP);
        int flags = android.os.Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent stopIntent = PendingIntent.getService(this, 1, stop, flags);
        builder.setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("EG.Train - رحلتك")
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(openApp());
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            builder.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,
                    "وقف", stopIntent).build());
        }
        return builder.build();
    }

    private PendingIntent openApp() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = android.os.Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        return PendingIntent.getActivity(this, 0, intent, flags);
    }

    private void save(boolean active, long distance, String stage, String next, String between,
                      int stationsLeft, long eta) {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, 0).edit();
        editor.putBoolean("active", active)
                .putString("dest", destination)
                .putLong("dist", distance)
                .putString("stage", stage)
                .putString("next", next)
                .putString("between", between)
                .putLong("left", stationsLeft)
                .putLong("eta", eta)
                .putLong("ts", System.currentTimeMillis())
                .apply();
    }

    private static String fmt(double meters) {
        if (meters >= 1000d) return (Math.round(meters / 100d) / 10d) + " كم";
        return (Math.round(meters / 50d) * 50) + " متر";
    }
}
